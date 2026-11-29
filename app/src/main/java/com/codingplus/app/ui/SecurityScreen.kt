package com.codingplus.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.codingplus.app.security.DeviceAuthentication
import com.codingplus.app.security.PatternRules
import com.codingplus.app.security.SecurityRepository
import com.codingplus.app.security.VerificationResult

@Composable
fun SecurityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val repository = remember { SecurityRepository(context) }
    var stage by remember { mutableStateOf(if (repository.isConfigured) "home" else "setup") }
    var pattern by remember { mutableStateOf(emptyList<Int>()) }
    var firstPattern by remember { mutableStateOf(emptyList<Int>()) }
    var recoveryCode by remember { mutableStateOf("") }
    var recoveryInput by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }

    fun handleResult(result: VerificationResult) {
        message = when (result) {
            VerificationResult.SUCCESS -> "Verification successful."
            VerificationResult.INVALID -> "That pattern or recovery code is incorrect."
            VerificationResult.LOCKED_OUT -> "Too many failed attempts. Wait ${repository.lockoutRemainingMs() / 1000 + 1} seconds."
            VerificationResult.NOT_CONFIGURED -> "Security setup is incomplete."
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("BACK") }
            Spacer(Modifier.width(8.dp))
            Text("SECURITY CENTER", color = Color(0xFF39C6FF), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        when (stage) {
            "setup" -> {
                Text("Create your gesture pattern", color = Color.White, fontSize = 20.sp)
                Text(
                    if (firstPattern.isEmpty()) "Draw a pattern using at least four different dots."
                    else "Draw the same pattern again to confirm it.",
                    color = Color(0xFF9AB0CC)
                )
                Spacer(Modifier.height(12.dp))
                PatternGrid(pattern, { pattern = it }, true)
                Text("Selected points: ${pattern.size}/9", color = Color(0xFF9AB0CC))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pattern = emptyList() }) { Text("Clear") }
                    Button(onClick = {
                        if (!PatternRules.isValid(pattern)) {
                            message = "Use at least four different dots."
                        } else if (firstPattern.isEmpty()) {
                            firstPattern = pattern
                            pattern = emptyList()
                            message = "Now confirm your pattern."
                        } else if (firstPattern == pattern) {
                            runCatching {
                                repository.saveNewPattern(pattern)
                                recoveryCode = repository.createRecoveryCode()
                                stage = "recovery"
                                message = ""
                            }.onFailure { message = it.message ?: "Could not save security setup." }
                        } else {
                            firstPattern = emptyList()
                            pattern = emptyList()
                            message = "Patterns did not match. Start again."
                        }
                    }) { Text(if (firstPattern.isEmpty()) "Continue" else "Confirm pattern") }
                }
            }
            "recovery" -> {
                Text("Save your recovery code", color = Color.White, fontSize = 20.sp)
                Text("This code is shown only during setup. Keep it somewhere private. Anyone with this code can recover access.", color = Color(0xFF9AB0CC))
                Spacer(Modifier.height(18.dp))
                Surface(color = Color(0xFF101827), shape = MaterialTheme.shapes.medium) {
                    Text(recoveryCode, Modifier.padding(16.dp), color = Color(0xFF39C6FF), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { stage = "home"; message = "Security setup completed." }) {
                    Text("I've saved my recovery code")
                }
            }
            "home" -> {
                Text("Security is configured", color = Color.White, fontSize = 20.sp)
                Text("Gesture pattern and recovery verifier are stored using an Android Keystore HMAC key.", color = Color(0xFF9AB0CC))
                Spacer(Modifier.height(14.dp))
                Button(onClick = {
                    stage = "unlock"
                    pattern = emptyList()
                    message = ""
                    unlocked = false
                }) { Text("Test secure authentication") }
                OutlinedButton(onClick = {
                    stage = "recovery_input"
                    recoveryInput = ""
                    message = ""
                    unlocked = false
                }) { Text("Use recovery code") }
                Text("Failed attempts: ${repository.failedAttempts()}", color = Color(0xFF9AB0CC), fontSize = 12.sp)
            }
            "unlock" -> {
                Text("Verify gesture pattern", color = Color.White, fontSize = 20.sp)
                PatternGrid(pattern, { pattern = it }, !unlocked)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pattern = emptyList() }) { Text("Clear") }
                    Button(enabled = !unlocked, onClick = {
                        val result = repository.verifyPattern(pattern)
                        if (result == VerificationResult.SUCCESS) {
                            if (activity == null) {
                                message = "Android activity unavailable; biometric prompt cannot open."
                            } else {
                                DeviceAuthentication.authenticate(
                                    activity,
                                    "CODING PLUS verification",
                                    "Confirm with an enrolled strong biometric or device screen lock"
                                ) { success, error ->
                                    unlocked = success
                                    message = if (success) {
                                        "Pattern and Android system authentication succeeded."
                                    } else {
                                        error ?: "System authentication was not completed."
                                    }
                                }
                            }
                        } else {
                            handleResult(result)
                        }
                        pattern = emptyList()
                    }) { Text("Verify") }
                }
                if (unlocked) Text("Protected authentication test passed.", color = Color(0xFF00D4B8))
            }
            "recovery_input" -> {
                Text("Account recovery", color = Color.White, fontSize = 20.sp)
                Text("Enter the recovery code you saved during setup.", color = Color(0xFF9AB0CC))
                OutlinedTextField(
                    value = recoveryInput,
                    onValueChange = { recoveryInput = it },
                    label = { Text("Recovery code") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true
                )
                Button(onClick = {
                    val result = repository.verifyRecoveryCode(recoveryInput)
                    handleResult(result)
                    unlocked = result == VerificationResult.SUCCESS
                    if (unlocked) stage = "recovery_verified"
                }) { Text("Verify recovery code") }
            }
            "recovery_verified" -> {
                Text("Recovery verified", color = Color.White, fontSize = 20.sp)
                Text("Your recovery code is valid. Generate and store a replacement if you believe the old code may have been exposed.", color = Color(0xFF9AB0CC))
                Button(onClick = { stage = "home"; message = "Recovery verification completed." }) { Text("Return to Security Center") }
            }
        }

        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = Color(0xFFFFC857))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "BiometricPrompt is provided by Android. The device chooses the supported strong biometric modality; this app does not perform camera-based face matching.",
            color = Color(0xFF7186A3),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun PatternGrid(
    pattern: List<Int>,
    onPatternChanged: (List<Int>) -> Unit,
    enabled: Boolean
) {
    val latestPattern by rememberUpdatedState(pattern)
    val latestCallback by rememberUpdatedState(onPatternChanged)
    Canvas(
        modifier = Modifier.size(270.dp).pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val width = size.width.toFloat()
                val height = size.height.toFloat()
                val radius = minOf(width, height) * 0.17f

                fun addPoint(position: Offset) {
                    val column = (position.x / (width / 3f)).toInt().coerceIn(0, 2)
                    val row = (position.y / (height / 3f)).toInt().coerceIn(0, 2)
                    val center = Offset((column + 0.5f) * width / 3f, (row + 0.5f) * height / 3f)
                    if ((position - center).getDistance() <= radius) {
                        val index = row * 3 + column
                        val current = latestPattern
                        if (index !in current) latestCallback(current + index)
                    }
                }

                addPoint(down.position)
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { change ->
                        if (change.pressed) {
                            addPoint(change.position)
                            change.consume()
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
    ) {
        val cellWidth = size.width / 3f
        val cellHeight = size.height / 3f
        val centers = (0..8).map { index ->
            Offset((index % 3 + 0.5f) * cellWidth, (index / 3 + 0.5f) * cellHeight)
        }
        pattern.zipWithNext().forEach { (start, end) ->
            drawLine(Color(0xFF39C6FF), centers[start], centers[end], strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
        }
        centers.forEachIndexed { index, center ->
            val selected = index in pattern
            drawCircle(
                color = if (selected) Color(0xFF39C6FF) else Color(0xFF7186A3),
                radius = if (selected) 15.dp.toPx() else 11.dp.toPx(),
                center = center
            )
        }
    }
}
