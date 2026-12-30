package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.local.GymProfileEntity
import com.example.data.local.MemberEntity
import com.example.data.local.MembershipPlanEntity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class CloudBackupManager(private val context: Context) {

    private val auth: com.google.firebase.auth.FirebaseAuth?
        get() = runCatching { Firebase.auth }.getOrNull()

    private val db: FirebaseFirestore?
        get() = runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        }.getOrNull()

    fun currentUserEmail(): String? = auth?.currentUser?.email
    fun currentUserId(): String? = auth?.currentUser?.uid

    private fun requireUserId(): String {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before using cloud backup.")
        }
        return uid
    }

    fun signInWithGoogle(
        activityContext: Context,
        scope: CoroutineScope,
        onSuccess: (String) -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = activityContext.findActivity() ?: run {
            onError("Unable to launch Google Sign-In without an Activity context")
            return
        }
        val clientId = try {
            activityContext.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onError("Google Sign-In configuration missing")
            return
        }
        if (clientId.isBlank()) {
            onError("Cloud backup requires google-services.json in the app module.")
            return
        }
        val activeAuth = auth ?: run {
            onError("Firebase is not configured in this build. Use local JSON backup or add google-services.json.")
            return
        }
        val credentialManager = CredentialManager.create(activityContext)
        val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    activeAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onSuccess(activeAuth.currentUser?.email ?: "Signed in")
                } else {
                    onError("Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onError(e.localizedMessage ?: "Sign in failed")
            }
        }
    }

    fun attemptSilentSignIn(scope: CoroutineScope, onSuccess: (String) -> Unit) {
        val activeAuth = auth ?: return
        if (activeAuth.currentUser != null) {
            onSuccess(activeAuth.currentUser?.email ?: "Signed in")
            return
        }
        val activity = context.findActivity() ?: return
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return
        }
        if (clientId.isBlank()) return
        val cm = CredentialManager.create(context)
        val opt = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val req = GetCredentialRequest.Builder().addCredentialOption(opt).build()
        scope.launch {
            try {
                val cred = cm.getCredential(activity, req).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    activeAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onSuccess(activeAuth.currentUser?.email ?: "Signed in")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Silent check failed; interactive button remains available
            }
        }
    }

    fun signOut(scope: CoroutineScope, onDone: () -> Unit) {
        val cm = CredentialManager.create(context)
        scope.launch {
            withContext(NonCancellable) {
                try {
                    cm.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    auth?.signOut()
                    onDone()
                }
            }
        }
    }

    suspend fun backupToCloud(
        profile: GymProfileEntity,
        members: List<MemberEntity>,
        plans: List<MembershipPlanEntity>
    ): Result<Int> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured in this build."))
            val userRef = firestore.collection("users").document(uid)
            path = userRef.path

            val profileDoc = mapOf(
                "userId" to uid,
                "displayName" to profile.ownerName.ifBlank { profile.gymName }.take(120),
                "email" to (auth?.currentUser?.email ?: profile.email).take(160),
                "role" to "OWNER",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profileDoc).await()

            val settingsRef = userRef.collection("settings").document("gym")
            path = settingsRef.path
            val settingsMap = mapOf(
                "gymName" to profile.gymName.ifBlank { "Sindagi" }.take(100),
                "ownerName" to profile.ownerName.ifBlank { profile.gymName }.take(100),
                "phone" to profile.phone.take(32),
                "whatsappNumber" to profile.whatsappNumber.take(32),
                "address" to profile.address.take(300),
                "currency" to "INR",
                "reminder7Days" to (profile.expiringSoonDays >= 7),
                "reminder3Days" to (profile.reminderDaysBefore >= 3),
                "reminderOnExpiry" to profile.reminderAfterExpiry,
                "whatsappTestMode" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            settingsRef.set(settingsMap).await()

            var syncedCount = 0
            for (plan in plans) {
                val pRef = userRef.collection("membershipPlans").document("plan_${plan.id}")
                path = pRef.path
                pRef.set(
                    mapOf(
                        "name" to plan.name.ifBlank { "Plan" }.take(80),
                        "durationDays" to plan.durationDays.coerceIn(1, 3650),
                        "durationLabel" to "${plan.durationDays} days".take(40),
                        "price" to plan.price.coerceIn(0.0, 10000000.0),
                        "description" to plan.description.take(400),
                        "active" to plan.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val now = System.currentTimeMillis()
            for (m in members) {
                if (m.fullName.isBlank() || m.phone.filter { it.isDigit() }.length < 7) continue
                val mRef = userRef.collection("members").document("member_${m.id}")
                path = mRef.path
                val status = when {
                    m.expiryDate < now -> "EXPIRED"
                    m.expiryDate <= now + 7L * 24 * 60 * 60 * 1000 -> "EXPIRING_SOON"
                    else -> "ACTIVE"
                }
                mRef.set(
                    mapOf(
                        "fullName" to m.fullName.take(120),
                        "phone" to m.phone.take(20),
                        "email" to m.email.take(160),
                        "joiningDate" to m.joiningDate.coerceAtLeast(1L),
                        "planId" to "plan_${m.planId.coerceAtLeast(1L)}",
                        "planName" to m.planName.ifBlank { "Monthly" }.take(80),
                        "startDate" to m.startDate.coerceAtLeast(1L),
                        "expiryDate" to m.expiryDate.coerceAtLeast(m.startDate.coerceAtLeast(1L)),
                        "totalFee" to m.totalFee.coerceIn(0.0, 10000000.0),
                        "amountPaid" to m.amountPaid.coerceIn(0.0, 10000000.0),
                        "pendingAmount" to m.pendingAmount.coerceIn(0.0, 10000000.0),
                        "qrToken" to "GYMCHIEF_${m.id}_${m.phone.takeLast(4).padStart(4, '0')}",
                        "whatsappConsent" to true,
                        "whatsappOptOut" to false,
                        "status" to status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                syncedCount++
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            Log.e("FirestoreError", "{\"operation\":\"BACKUP\",\"path\":\"$path\",\"code\":\"${e.code}\",\"message\":\"${e.message}\"}")
            Result.failure(e)
        } catch (e: Exception) {
            Log.e("FirestoreError", "{\"operation\":\"BACKUP\",\"path\":\"$path\",\"message\":\"${e.message}\"}")
            Result.failure(e)
        }
    }

    suspend fun restoreMembersFromCloud(): Result<List<MemberEntity>> {
        var path = "users/unauthenticated/members"
        return try {
            val uid = requireUserId()
            val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured in this build."))
            val ref = firestore.collection("users").document(uid).collection("members")
            path = ref.path
            val snap = ref.get().await()
            val list = snap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val name = data["fullName"] as? String ?: return@mapNotNull null
                val phone = data["phone"] as? String ?: return@mapNotNull null
                MemberEntity(
                    fullName = name,
                    phone = phone,
                    email = data["email"] as? String ?: "",
                    joiningDate = (data["joiningDate"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    planName = data["planName"] as? String ?: "Monthly",
                    startDate = (data["startDate"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    expiryDate = (data["expiryDate"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    totalFee = (data["totalFee"] as? Number)?.toDouble() ?: 0.0,
                    amountPaid = (data["amountPaid"] as? Number)?.toDouble() ?: 0.0
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("FirestoreError", "{\"operation\":\"RESTORE\",\"path\":\"$path\",\"message\":\"${e.message}\"}")
            Result.failure(e)
        }
    }
}
