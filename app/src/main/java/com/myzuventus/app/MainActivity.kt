package com.myzuventus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ZuventusApp() }
    }
}

private class LocalPasswordStore(context: android.content.Context) {
    private val prefs = context.getSharedPreferences("my_zuventus_security", android.content.Context.MODE_PRIVATE)
    fun hasPassword(): Boolean = prefs.contains("password_hash") && prefs.contains("password_salt")

    fun setPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(password, salt)
        prefs.edit()
            .putString("password_salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            .putString("password_hash", android.util.Base64.encodeToString(hash, android.util.Base64.NO_WRAP))
            .apply()
    }

    fun verify(password: String): Boolean {
        val saltText = prefs.getString("password_salt", null) ?: return false
        val hashText = prefs.getString("password_hash", null) ?: return false
        val salt = android.util.Base64.decode(saltText, android.util.Base64.NO_WRAP)
        val expected = android.util.Base64.decode(hashText, android.util.Base64.NO_WRAP)
        return MessageDigest.isEqual(expected, derive(password, salt))
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZuventusApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val db = remember { UserDatabase(context) }
    val passwordStore = remember { LocalPasswordStore(context) }
    var passwordExists by remember { mutableStateOf(passwordStore.hasPassword()) }
    var loggedIn by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }

    var allDoctors by remember { mutableStateOf(emptyList<Doctor>()) }
    var market by remember { mutableStateOf("All markets") }
    var specialty by remember { mutableStateOf("All specialties") }
    var frequency by remember { mutableStateOf("All frequencies") }
    var search by remember { mutableStateOf("") }
    var selectedDoctor by remember { mutableStateOf<Doctor?>(null) }
    var focusText by remember { mutableStateOf("") }
    var prescribingText by remember { mutableStateOf("") }

    fun refresh() { allDoctors = db.allDoctors() }
    LaunchedEffect(loggedIn) { if (loggedIn) refresh() }

    val markets = remember(allDoctors) { listOf("All markets") + allDoctors.map { it.town }.distinct().sorted() }
    val specialties = remember(allDoctors) { listOf("All specialties") + allDoctors.map { it.specialty }.distinct().sorted() }
    val frequencies = listOf("All frequencies", "1 Visit", "2 Visit", "3 Visit")
    val visibleDoctors = allDoctors.filter { d ->
        (market == "All markets" || d.town == market) &&
        (specialty == "All specialties" || d.specialty == specialty) &&
        (frequency == "All frequencies" || d.frequency == frequency) &&
        (search.isBlank() || d.name.contains(search, true) || d.uid.contains(search, true))
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF174E91))) {
        Scaffold(topBar = {
            TopAppBar(title = {
                Column {
                    Text("My Zuventus", fontWeight = FontWeight.Bold)
                    if (loggedIn) Text("${allDoctors.size} doctors stored on this phone", style = MaterialTheme.typography.labelSmall)
                }
            }, actions = {
                if (loggedIn) TextButton(onClick = { loggedIn = false; password = "" }) { Text("Lock") }
            })
        }) { padding ->
            if (!loggedIn) {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (passwordExists) "Enter app password" else "Create your app password",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (passwordExists) "Enter your password to open your doctor directory. No internet is needed."
                        else "Set one password for this app. Keep it safe; it cannot be recovered if forgotten.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        label = { Text("Password") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, visualTransformation = PasswordVisualTransformation()
                    )
                    if (!passwordExists) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = confirmPassword, onValueChange = { confirmPassword = it },
                            label = { Text("Confirm password") }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true, visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        enabled = password.isNotEmpty() && (passwordExists || confirmPassword.isNotEmpty()),
                        onClick = {
                            if (passwordExists) {
                                if (passwordStore.verify(password)) {
                                    loggedIn = true; notice = ""
                                } else notice = "Incorrect password. Try again."
                            } else if (password.length < 6) {
                                notice = "Please choose a password with at least 6 characters."
                            } else if (password != confirmPassword) {
                                notice = "The passwords do not match."
                            } else {
                                passwordStore.setPassword(password)
                                passwordExists = true
                                loggedIn = true
                                notice = "Password created on this phone."
                            }
                        }, modifier = Modifier.fillMaxWidth()
                    ) { Text(if (passwordExists) "Unlock My Zuventus" else "Set password and continue") }
                    if (notice.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(notice, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Offline password login • Data saved on this phone", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(8.dp))
                    Text("Find doctors", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(search, { search = it }, label = { Text("Search doctor name or UID") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    FilterDropdown("Market area", market, markets) { market = it }
                    FilterDropdown("Speciality", specialty, specialties) { specialty = it }
                    FilterDropdown("No. of visits", frequency, frequencies) { frequency = it }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${visibleDoctors.size} matching doctors", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = {
                            market = "All markets"; specialty = "All specialties"
                            frequency = "All frequencies"; search = ""
                        }) { Text("Clear filters") }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleDoctors, key = { it.uid }) { doctor ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedDoctor = doctor
                                    focusText = doctor.focusBrands
                                    prescribingText = doctor.prescribingBrands
                                }, shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(doctor.name, fontWeight = FontWeight.Bold)
                                    Text("${doctor.specialty} • ${doctor.frequency}")
                                    Text(doctor.town, style = MaterialTheme.typography.bodySmall)
                                    Text("UID: ${doctor.uid}", style = MaterialTheme.typography.labelSmall)
                                    if (doctor.focusBrands.isNotBlank()) Text("Focus: ${doctor.focusBrands}", style = MaterialTheme.typography.bodySmall)
                                    if (doctor.prescribingBrands.isNotBlank()) Text("Prescribing: ${doctor.prescribingBrands}", style = MaterialTheme.typography.bodySmall)
                                    Text("Tap to view / edit brands", color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedDoctor?.let { doctor ->
            AlertDialog(
                onDismissRequest = { selectedDoctor = null },
                title = { Text(doctor.name) },
                text = {
                    Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
                        Text("${doctor.specialty} • ${doctor.frequency}")
                        Text("Market: ${doctor.town}")
                        Text("UID: ${doctor.uid}")
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(value = focusText, onValueChange = { focusText = it },
                            label = { Text("Focus Brands") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = prescribingText, onValueChange = { prescribingText = it },
                            label = { Text("Prescribing Brands") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        db.saveBrands(doctor.uid, focusText.trim(), prescribingText.trim())
                        refresh(); selectedDoctor = null; notice = "Brand details saved on this phone"
                    }) { Text("Save changes") }
                },
                dismissButton = { TextButton(onClick = { selectedDoctor = null }) { Text("Cancel") } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(label: String, selected: String, options: List<String>, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(value = selected, onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option -> DropdownMenuItem(text = { Text(option) },
                onClick = { onSelected(option); expanded = false }) }
        }
    }
}
