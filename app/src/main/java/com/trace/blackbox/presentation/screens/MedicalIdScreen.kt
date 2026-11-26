package com.trace.blackbox.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.data.repository.SafetyRepository
import com.trace.blackbox.domain.model.MedicalId
import com.trace.blackbox.presentation.components.CyberButton
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun MedicalIdScreen(
    safetyRepository: SafetyRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var allergies by remember { mutableStateOf("") }
    var medications by remember { mutableStateOf("") }
    var conditions by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var organDonor by remember { mutableStateOf(false) }
    var isSavedSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val med = safetyRepository.getMedicalId()
        fullName = med.fullName
        bloodGroup = med.bloodGroup
        allergies = med.allergies
        medications = med.medications
        conditions = med.conditions
        notes = med.emergencyNotes
        organDonor = med.organDonor
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Back Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = CyberCyan)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "EMERGENCY MEDICAL ID",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Encrypted Local Emergency Profile",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        TraceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "FIRST RESPONDER TRIAGE PROFILE",
                    color = CyberEmerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "This profile is available during critical emergencies. All fields are completely optional and stored securely on-device.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; isSavedSuccess = false },
            label = { Text("Full Legal Name", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = bloodGroup,
            onValueChange = { bloodGroup = it; isSavedSuccess = false },
            label = { Text("Blood Group (e.g. O+, A+, B-, AB+)", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = allergies,
            onValueChange = { allergies = it; isSavedSuccess = false },
            label = { Text("Known Allergies (e.g. Penicillin, Peanuts)", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = medications,
            onValueChange = { medications = it; isSavedSuccess = false },
            label = { Text("Current Daily Medications", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = conditions,
            onValueChange = { conditions = it; isSavedSuccess = false },
            label = { Text("Pre-existing Medical Conditions / Cardiac / Diabetes", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it; isSavedSuccess = false },
            label = { Text("Special Emergency Instructions", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Organ Donor Switch
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Organ Donor", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "Marked on emergency manifest", color = TextMuted, fontSize = 11.sp)
            }
            Switch(
                checked = organDonor,
                onCheckedChange = { organDonor = it; isSavedSuccess = false },
                colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = CyberEmerald)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isSavedSuccess) {
            Text(
                text = "✓ Medical ID saved & encrypted successfully",
                color = CyberEmerald,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        CyberButton(
            text = "Save Medical ID",
            onClick = {
                scope.launch {
                    val updated = MedicalId(
                        id = 1,
                        fullName = fullName,
                        bloodGroup = bloodGroup,
                        allergies = allergies,
                        medications = medications,
                        conditions = conditions,
                        emergencyNotes = notes,
                        organDonor = organDonor,
                        updatedAt = System.currentTimeMillis()
                    )
                    safetyRepository.saveMedicalId(updated)
                    isSavedSuccess = true
                }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Default.Save
        )
    }
}

