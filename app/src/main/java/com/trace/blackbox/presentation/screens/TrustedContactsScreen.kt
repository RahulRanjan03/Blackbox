package com.trace.blackbox.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.data.repository.SafetyRepository
import com.trace.blackbox.domain.model.TrustedContact
import com.trace.blackbox.presentation.components.CyberButton
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberAmber
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCrimson
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.ElectricBlue
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun TrustedContactsScreen(
    safetyRepository: SafetyRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var contacts by remember { mutableStateOf<List<TrustedContact>>(emptyList()) }

    var isAddingNew by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var relationshipInput by remember { mutableStateOf("") }
    var notifySos by remember { mutableStateOf(true) }
    var notifyJourney by remember { mutableStateOf(true) }

    val refresh = {
        scope.launch {
            contacts = safetyRepository.getTrustedContacts()
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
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
                    text = "TRUSTED CONTACTS",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${contacts.size} configured emergency sentinels",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (isAddingNew) {
            TraceCard {
                Text(
                    text = "ADD NEW TRUSTED CONTACT",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Contact Name", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Phone Number (+91...)", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = relationshipInput,
                    onValueChange = { relationshipInput = it },
                    label = { Text("Relationship (e.g. Spouse, Parent, Friend)", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = notifySos,
                        onCheckedChange = { notifySos = it },
                        colors = CheckboxDefaults.colors(checkedColor = CyberCyan)
                    )
                    Text("Notify on Emergency SOS freeze", color = TextPrimary, fontSize = 12.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = notifyJourney,
                        onCheckedChange = { notifyJourney = it },
                        colors = CheckboxDefaults.colors(checkedColor = CyberCyan)
                    )
                    Text("Notify on Journey overdue", color = TextPrimary, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberButton(
                        text = "Save Contact",
                        onClick = {
                            if (nameInput.isNotBlank() && phoneInput.isNotBlank()) {
                                scope.launch {
                                    safetyRepository.addContact(
                                        TrustedContact(
                                            name = nameInput,
                                            phone = phoneInput,
                                            relationship = relationshipInput.ifBlank { "Contact" },
                                            notifyOnSos = notifySos,
                                            notifyOnJourney = notifyJourney
                                        )
                                    )
                                    nameInput = ""
                                    phoneInput = ""
                                    relationshipInput = ""
                                    isAddingNew = false
                                    refresh()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    CyberButton(
                        text = "Cancel",
                        onClick = { isAddingNew = false },
                        isDanger = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            CyberButton(
                text = "+ Add Trusted Contact",
                onClick = { isAddingNew = true },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Add
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (contacts.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No trusted contacts configured yet", color = TextSecondary, fontSize = 14.sp)
                    Text("Add 1-3 emergency contacts to receive your coordinates during a crash or SOS.", color = TextMuted, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                items(contacts, key = { it.id }) { contact ->
                    TraceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = contact.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CyberCyan.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = contact.relationship.uppercase(), color = CyberCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Phone, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = contact.phone, color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row {
                                    if (contact.notifyOnSos) {
                                        Text(text = "• SOS Alert ", color = CyberAmber, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    if (contact.notifyOnJourney) {
                                        Text(text = "• Journey Monitor", color = ElectricBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        safetyRepository.deleteContact(contact.id)
                                        refresh()
                                    }
                                }
                            ) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = CyberCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

