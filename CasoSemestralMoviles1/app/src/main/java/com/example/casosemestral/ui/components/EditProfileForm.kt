package com.example.casosemestral.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.casosemestral.data.UserAccount
import com.example.casosemestral.ui.ProfileFieldErrors

/** Formulario para editar nombre, apellido y correo. La validación está en CorpalivViewModel. */
@Composable
fun EditProfileForm(
    account: UserAccount,
    errors: ProfileFieldErrors,
    isSaving: Boolean,
    onSave: (firstName: String, lastName: String, email: String) -> Unit,
    onCancel: () -> Unit
) {
    var firstName by remember(account) { mutableStateOf(account.firstName) }
    var lastName by remember(account) { mutableStateOf(account.lastName) }
    var email by remember(account) { mutableStateOf(account.email) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProfileField(value = firstName, label = "Nombre *", error = errors.firstNameError, onValueChange = { firstName = it })
        ProfileField(value = lastName, label = "Apellido", error = null, onValueChange = { lastName = it })
        ProfileField(value = email, label = "Correo Electrónico *", error = errors.emailError, onValueChange = { email = it })

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = { onSave(firstName, lastName, email) },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isSaving) "Guardando..." else "Guardar")
            }
        }
    }
}

@Composable
private fun ProfileField(
    value: String,
    label: String,
    error: String?,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        trailingIcon = error?.let {
            { Icon(Icons.Default.Error, contentDescription = "Campo con error", tint = MaterialTheme.colorScheme.error) }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
