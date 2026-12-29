const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_sohail_123";
const OTHER_UID = "other_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all access", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(OWNER_UID).get());
  await assertFails(db.collection("users").doc(OWNER_UID).collection("members").get());
  await assertFails(db.collection("users").doc(OWNER_UID).collection("payments").get());
});

test("Owner can create/update profile and settings; other users blocked", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      displayName: "Sohail",
      email: "sohail@goldsymg.example",
      role: "OWNER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user read and shadow role escalation
  await assertFails(otherDb.collection("users").doc(OWNER_UID).get());
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      role: "SUPERADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("settings").doc("gym").set({
      gymName: "golds.ymg",
      ownerName: "Sohail",
      currency: "INR",
      reminder7Days: true,
      reminder3Days: true,
      reminderOnExpiry: true,
      whatsappTestMode: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    otherDb.collection("users").doc(OWNER_UID).collection("settings").doc("gym").get()
  );
});

test("Member CRUD enforces schema, immutable qrToken, no extra id field, and ownership", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const memberRef = ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("mem_1");

  const validMember = {
    fullName: "Arjun Rao",
    phone: "9876543210",
    joiningDate: 1735000000000,
    planId: "plan_monthly",
    planName: "Monthly",
    startDate: 1735000000000,
    expiryDate: 1737592000000,
    totalFee: 1500,
    amountPaid: 1000,
    pendingAmount: 500,
    qrToken: "GYMPRO-MEM1-ABCD1234",
    whatsappConsent: true,
    whatsappOptOut: false,
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(memberRef.set(validMember));

  // Partial update allowed
  await assertSucceeds(
    memberRef.update({
      amountPaid: 1500,
      pendingAmount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject qrToken overwrite
  await assertFails(
    memberRef.update({
      qrToken: "SPOOFED-TOKEN-9999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("mem_2").set({
      ...validMember,
      id: "mem_2",
    })
  );

  // Reject future timestamp
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc("mem_3").set({
      ...validMember,
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user list denied
  await assertFails(
    otherDb.collection("users").doc(OWNER_UID).collection("members").get()
  );
  // Owner list succeeds
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").get()
  );
});

test("Payments and auditLogs are immutable after creation; attendance supports check-out update", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const payRef = ownerDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_1");
  await assertSucceeds(
    payRef.set({
      memberId: "mem_1",
      memberName: "Arjun Rao",
      amount: 1000,
      paymentDate: 1735000000000,
      method: "UPI",
      receiptNumber: "GP-2026-0001",
      balanceAfter: 500,
      createdAt: now,
    })
  );
  // Payments cannot be mutated
  await assertFails(payRef.update({ amount: 5000 }));

  const attRef = ownerDb.collection("users").doc(OWNER_UID).collection("attendance").doc("att_1");
  await assertSucceeds(
    attRef.set({
      memberId: "mem_1",
      memberName: "Arjun Rao",
      dateKey: "2026-12-29",
      checkInMillis: 1735000000000,
      qrTokenHash: "sha256abc12345",
      source: "QR_SCAN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    attRef.update({
      checkOutMillis: 1735003600000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject checkOut before checkIn
  await assertFails(
    attRef.update({
      checkOutMillis: 1734999999000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const auditRef = ownerDb.collection("users").doc(OWNER_UID).collection("auditLogs").doc("aud_1");
  await assertSucceeds(
    auditRef.set({
      action: "CREATE_MEMBER",
      entityType: "MEMBER",
      entityId: "mem_1",
      summary: "Registered Arjun Rao",
      actorUid: OWNER_UID,
      createdAt: now,
    })
  );
  await assertFails(auditRef.update({ summary: "Tampered" }));
  await assertFails(auditRef.delete());
});

test("Plans, trainers, workout plans, notifications, and whatsappLogs validate cleanly", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("membershipPlans").doc("plan_1").set({
      name: "Monthly",
      durationDays: 30,
      durationLabel: "1 Month",
      price: 1500,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("trainers").doc("tr_1").set({
      fullName: "Vikram Singh",
      phone: "9812345678",
      specialization: "Strength",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("workoutPlans").doc("wp_1").set({
      name: "Push Pull Legs",
      level: "Intermediate",
      monday: "Bench Press | 4x8",
      createdAt: now,
      updatedAt: now,
    })
  );

  const notifRef = ownerDb.collection("users").doc(OWNER_UID).collection("notifications").doc("n_1");
  await assertSucceeds(
    notifRef.set({
      type: "NEW_MEMBER",
      title: "New Member",
      message: "Arjun Rao joined Monthly plan",
      relatedMemberId: "mem_1",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    notifRef.update({ read: true, updatedAt: new Date(Date.now() - 1000) })
  );

  const waRef = ownerDb.collection("users").doc(OWNER_UID).collection("whatsappLogs").doc("wa_1");
  await assertSucceeds(
    waRef.set({
      memberId: "mem_1",
      memberName: "Arjun Rao",
      phone: "9876543210",
      category: "WELCOME",
      templateName: "gym_welcome_v1",
      messagePreview: "Welcome to golds.ymg!",
      status: "SIMULATED",
      dedupeKey: "WELCOME_mem_1_2026-12-29",
      retryCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    waRef.update({
      status: "PENDING_CONFIG",
      retryCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
