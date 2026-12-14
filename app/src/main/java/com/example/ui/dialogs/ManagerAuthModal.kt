package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Dialog requiring manager authentication (PIN) to authorize sensitive managerial actions
 * when initiated by a Cashier (such as issuing refunds, accessing settings, or editing completed sales).
 */
@Composable
fun ManagerAuthModal(
    actionTitle: String = "Manager Authorization Required",
    actionDescription: String = "This action requires manager approval. Please enter a Manager PIN to proceed.",
    onDismiss: () -> Unit,
    onAuthorize: (pin: String) -> Boolean,
    onSuccess: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "Security Authorization",
                tint = GoldPrimary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = actionTitle,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = actionDescription,
                    fontSize = 12.sp,
                    color = TextGrayLight
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            pinInput = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Manager PIN (e.g. 1111 / 2222)", color = TextGrayMuted, fontSize = 11.sp) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = TextGrayMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manager_pin_auth_input")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.isBlank()) {
                        errorMessage = "Please enter Manager PIN"
                        return@Button
                    }
                    val authorized = onAuthorize(pinInput)
                    if (authorized) {
                        onSuccess()
                        onDismiss()
                    } else {
                        errorMessage = "Access Denied: Invalid Manager PIN or Unauthorized Role."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("confirm_manager_auth_btn")
            ) {
                Text("AUTHORIZE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_manager_auth_btn")
            ) {
                Text("CANCEL", color = TextGrayMuted)
            }
        }
    )
}
