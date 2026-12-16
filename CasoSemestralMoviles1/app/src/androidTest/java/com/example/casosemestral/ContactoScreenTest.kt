package com.example.casosemestral

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.casosemestral.ui.CorpalivUiState
import com.example.casosemestral.ui.screens.ContactoScreen
import com.example.casosemestral.ui.theme.CasoSemestralTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas instrumentadas de interfaz (Compose) para ContactoScreen.
 * Se ejecutan en un emulador o teléfono conectado.
 * ContactoScreen recibe el estado y los eventos por parámetro, así que se prueba sin ViewModel ni backend.
 */
@RunWith(AndroidJUnit4::class)
class ContactoScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val textoBoton = "Confirmar Intención de Donación"

    private fun mostrarPantalla(
        uiState: CorpalivUiState = CorpalivUiState(),
        onNameChanged: (String) -> Unit = {},
        onSubmit: () -> Unit = {},
        onDismiss: () -> Unit = {}
    ) {
        composeRule.setContent {
            CasoSemestralTheme {
                ContactoScreen(
                    uiState = uiState,
                    onNameChanged = onNameChanged,
                    onEmailChanged = {},
                    onPhoneChanged = {},
                    onOrganizationChanged = {},
                    onTypeChanged = {},
                    onMessageChanged = {},
                    onSubmit = onSubmit,
                    onDismissSuccessDialog = onDismiss
                )
            }
        }
    }

    // La pantalla es un LazyColumn: hay que desplazarse hasta el elemento antes de verificarlo
    private fun desplazarHasta(texto: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(texto))
    }

    @Test
    fun muestraElTituloDelFormulario() {
        mostrarPantalla()

        composeRule.onNodeWithText("Registro de Donaciones & Voluntariado").assertIsDisplayed()
    }

    @Test
    fun escribirEnNombre_enviaElTextoAlCallback() {
        var nombreRecibido = ""
        mostrarPantalla(onNameChanged = { nombreRecibido = it })

        composeRule.onNodeWithText("Nombre Completo *").performTextInput("Ana")

        assertEquals("Ana", nombreRecibido)
    }

    @Test
    fun presionarConfirmar_ejecutaOnSubmit() {
        var enviado = false
        mostrarPantalla(onSubmit = { enviado = true })

        desplazarHasta(textoBoton)
        composeRule.onNodeWithText(textoBoton).performClick()

        assertTrue(enviado)
    }

    @Test
    fun conMensajeDeError_loMuestraEnPantalla() {
        val error = "Por favor completa tu nombre y correo electrónico."
        mostrarPantalla(uiState = CorpalivUiState(formErrorMessage = error))

        desplazarHasta(error)
        composeRule.onNodeWithText(error).assertIsDisplayed()
    }

    @Test
    fun mientrasEnvia_elBotonQuedaDeshabilitadoYSinTexto() {
        mostrarPantalla(uiState = CorpalivUiState(isFormSubmitting = true))

        // Mientras envía, el botón muestra un indicador de carga en vez del texto
        val botonDeshabilitado = hasClickAction() and isNotEnabled()
        composeRule.onNode(hasScrollAction()).performScrollToNode(botonDeshabilitado)

        composeRule.onNode(botonDeshabilitado).assertExists()
        composeRule.onNodeWithText(textoBoton).assertDoesNotExist()
    }

    @Test
    fun conEnvioExitoso_muestraDialogoYAceptarLoCierra() {
        var cerrado = false
        mostrarPantalla(
            uiState = CorpalivUiState(isFormSubmittedSuccessfully = true),
            onDismiss = { cerrado = true }
        )

        composeRule.onNodeWithText("¡Aporte / Registro Recibido!").assertIsDisplayed()
        composeRule.onNodeWithText("Aceptar").performClick()

        assertTrue(cerrado)
    }
}
