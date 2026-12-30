package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Member
import com.example.data.model.Trainer
import com.example.data.model.WorkoutPlan
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GymCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.OnTealDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun TrainersWorkoutsScreen(
    initialTab: Int = 0,
    trainers: List<Trainer>,
    workouts: List<WorkoutPlan>,
    members: List<Member>,
    onSaveTrainer: (Trainer, () -> Unit) -> Unit,
    onDeleteTrainer: (String) -> Unit,
    onSaveWorkout: (WorkoutPlan, () -> Unit) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    onAssignWorkout: (String, WorkoutPlan) -> Unit,
    isTrainerMode: Boolean = false
) {
    var tab by remember(initialTab, isTrainerMode) { mutableIntStateOf(if (isTrainerMode) 1 else initialTab) }
    var editingTrainer by remember { mutableStateOf<Trainer?>(null) }
    var showTrainerDlg by remember { mutableStateOf(false) }
    var deletingTrainer by remember { mutableStateOf<Trainer?>(null) }

    var editingWorkout by remember { mutableStateOf<WorkoutPlan?>(null) }
    var showWorkoutDlg by remember { mutableStateOf(false) }
    var deletingWorkout by remember { mutableStateOf<WorkoutPlan?>(null) }
    var assigningWorkout by remember { mutableStateOf<WorkoutPlan?>(null) }

    Scaffold(
        containerColor = CharcoalBase,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (tab == 0) {
                        editingTrainer = null; showTrainerDlg = true
                    } else {
                        editingWorkout = null; showWorkoutDlg = true
                    }
                },
                containerColor = TealPrimary,
                contentColor = OnTealDark
            ) {
                Icon(Icons.Outlined.Add, contentDescription = if (tab == 0) "Add Trainer" else "Add Workout Plan")
            }
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).background(CharcoalBase)) {
            if (!isTrainerMode) {
                TabRow(selectedTabIndex = tab, containerColor = CharcoalBase) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Trainers (${trainers.size})") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Workouts (${workouts.size})") })
                }
            }

            if (tab == 0) {
                if (trainers.isEmpty()) {
                    Column(Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Person,
                            title = "No Trainers Added",
                            description = "Add trainers with contact info, availability, and workout schedules.",
                            actionLabel = "Add Trainer",
                            onAction = { editingTrainer = null; showTrainerDlg = true }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(trainers, key = { it.id }) { t ->
                            val assignedCount = members.count { it.trainerId == t.id }
                            GymCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(t.fullName, style = MaterialTheme.typography.titleLarge)
                                            Spacer(Modifier.width(8.dp))
                                            StatusPill(
                                                if (t.active) "Active" else "Inactive",
                                                if (t.active) StatusSuccess else TextTertiary,
                                                if (t.active) StatusSuccessContainer else CharcoalBase
                                            )
                                        }
                                        Text(t.phone, style = MaterialTheme.typography.bodySmall, color = TealBright)
                                        if (t.specialization.isNotBlank()) Text("Specialty: ${t.specialization}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        if (t.availability.isNotBlank()) Text("Hours: ${t.availability}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        if (t.schedule.isNotBlank()) Text("Schedule: ${t.schedule}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Assigned members: $assignedCount", style = MaterialTheme.typography.labelMedium, color = TealPrimary)
                                    }
                                    Row {
                                        IconButton(onClick = { editingTrainer = t; showTrainerDlg = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Trainer", tint = TealBright)
                                        }
                                        IconButton(onClick = { deletingTrainer = t }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Trainer", tint = StatusError)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            } else {
                if (workouts.isEmpty()) {
                    Column(Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.FitnessCenter,
                            title = "No Workout Plans",
                            description = "Create Monday–Sunday workout routines and assign them directly to members.",
                            actionLabel = "Create Routine",
                            onAction = { editingWorkout = null; showWorkoutDlg = true }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(workouts, key = { it.id }) { w ->
                            GymCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(w.name, style = MaterialTheme.typography.titleLarge)
                                        Text("Level: ${w.level.ifBlank { "All" }}", style = MaterialTheme.typography.bodySmall, color = TealBright)
                                        if (w.description.isNotBlank()) Text(w.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Row {
                                        IconButton(onClick = { editingWorkout = w; showWorkoutDlg = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Workout", tint = TealBright)
                                        }
                                        IconButton(onClick = { deletingWorkout = w }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Workout", tint = StatusError)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                w.dayEntries().filter { it.second.isNotBlank() }.forEach { (day, content) ->
                                    Text("$day: $content", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { assigningWorkout = w },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.AssignmentInd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Assign to Member")
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showTrainerDlg) {
        var name by remember { mutableStateOf(editingTrainer?.fullName ?: "") }
        var phone by remember { mutableStateOf(editingTrainer?.phone ?: "") }
        var spec by remember { mutableStateOf(editingTrainer?.specialization ?: "") }
        var avail by remember { mutableStateOf(editingTrainer?.availability ?: "") }
        var sched by remember { mutableStateOf(editingTrainer?.schedule ?: "") }
        var active by remember { mutableStateOf(editingTrainer?.active ?: true) }
        AlertDialog(
            onDismissRequest = { showTrainerDlg = false },
            title = { Text(if (editingTrainer == null) "Add Trainer" else "Edit Trainer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Specialization") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = avail, onValueChange = { avail = it }, label = { Text("Availability (e.g. 6AM–11AM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sched, onValueChange = { sched = it }, label = { Text("Workout Schedule") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && phone.isNotBlank()) {
                            onSaveTrainer(
                                (editingTrainer ?: Trainer()).copy(
                                    fullName = name.trim(), phone = phone.trim(),
                                    specialization = spec.trim(), availability = avail.trim(),
                                    schedule = sched.trim(), active = active
                                )
                            ) { showTrainerDlg = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTrainerDlg = false }) { Text("Cancel") } }
        )
    }

    if (showWorkoutDlg) {
        var name by remember { mutableStateOf(editingWorkout?.name ?: "") }
        var desc by remember { mutableStateOf(editingWorkout?.description ?: "") }
        var level by remember { mutableStateOf(editingWorkout?.level ?: "Intermediate") }
        var mon by remember { mutableStateOf(editingWorkout?.monday ?: "") }
        var tue by remember { mutableStateOf(editingWorkout?.tuesday ?: "") }
        var wed by remember { mutableStateOf(editingWorkout?.wednesday ?: "") }
        var thu by remember { mutableStateOf(editingWorkout?.thursday ?: "") }
        var fri by remember { mutableStateOf(editingWorkout?.friday ?: "") }
        var sat by remember { mutableStateOf(editingWorkout?.saturday ?: "") }
        var sun by remember { mutableStateOf(editingWorkout?.sunday ?: "") }

        AlertDialog(
            onDismissRequest = { showWorkoutDlg = false },
            title = { Text(if (editingWorkout == null) "Create Workout Plan" else "Edit Workout Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = level, onValueChange = { level = it }, label = { Text("Level") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Notes / Goal") }, modifier = Modifier.fillMaxWidth())
                    Text("Exercise | Sets x Reps | Notes", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    OutlinedTextField(value = mon, onValueChange = { mon = it }, label = { Text("Monday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tue, onValueChange = { tue = it }, label = { Text("Tuesday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = wed, onValueChange = { wed = it }, label = { Text("Wednesday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = thu, onValueChange = { thu = it }, label = { Text("Thursday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fri, onValueChange = { fri = it }, label = { Text("Friday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sat, onValueChange = { sat = it }, label = { Text("Saturday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sun, onValueChange = { sun = it }, label = { Text("Sunday") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveWorkout(
                                (editingWorkout ?: WorkoutPlan()).copy(
                                    name = name.trim(), description = desc.trim(), level = level.trim(),
                                    monday = mon.trim(), tuesday = tue.trim(), wednesday = wed.trim(),
                                    thursday = thu.trim(), friday = fri.trim(), saturday = sat.trim(), sunday = sun.trim()
                                )
                            ) { showWorkoutDlg = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = OnTealDark)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showWorkoutDlg = false }) { Text("Cancel") } }
        )
    }

    if (assigningWorkout != null) {
        val wk = assigningWorkout!!
        AlertDialog(
            onDismissRequest = { assigningWorkout = null },
            title = { Text("Assign \"${wk.name}\"") },
            text = {
                if (members.isEmpty()) {
                    Text("No members available yet.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        members.forEach { m ->
                            OutlinedButton(
                                onClick = {
                                    onAssignWorkout(m.id, wk)
                                    assigningWorkout = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(m.fullName)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { assigningWorkout = null }) { Text("Close") } }
        )
    }

    deletingTrainer?.let { t ->
        ConfirmDeleteDialog("Remove Trainer", "Remove ${t.fullName}?", { onDeleteTrainer(t.id); deletingTrainer = null }, { deletingTrainer = null })
    }
    deletingWorkout?.let { w ->
        ConfirmDeleteDialog("Delete Workout Plan", "Delete \"${w.name}\"?", { onDeleteWorkout(w.id); deletingWorkout = null }, { deletingWorkout = null })
    }
}
