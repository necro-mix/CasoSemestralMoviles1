package com.example.casosemestral

import com.example.casosemestral.util.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de PasswordHasher.
 * Se ejecutan en el PC (JVM), sin emulador ni backend.
 */
class PasswordHasherTest {

    @Test
    fun hashPassword_noGuardaLaClaveEnTextoPlano() {
        val clave = "Seguro-xX91!!"

        val hash = PasswordHasher.hashPassword(clave)

        assertNotEquals(clave, hash)
        assertFalse(hash.contains(clave))
    }

    @Test
    fun hashPassword_tieneFormatoSaltDosPuntosHash() {
        val hash = PasswordHasher.hashPassword("Seguro-xX91!!")

        val partes = hash.split(":")
        assertEquals(2, partes.size)
        // salt de 16 bytes = 32 caracteres hex; hash de 256 bits = 64 caracteres hex
        assertEquals(32, partes[0].length)
        assertEquals(64, partes[1].length)
    }

    @Test
    fun hashPassword_mismaClaveGeneraHashesDistintosPorElSalt() {
        val clave = "Seguro-xX91!!"

        val hash1 = PasswordHasher.hashPassword(clave)
        val hash2 = PasswordHasher.hashPassword(clave)

        assertNotEquals(hash1, hash2)
    }

    @Test
    fun verifyPassword_aceptaLaClaveCorrecta() {
        val clave = "Seguro-xX91!!"
        val hash = PasswordHasher.hashPassword(clave)

        assertTrue(PasswordHasher.verifyPassword(clave, hash))
    }

    @Test
    fun verifyPassword_rechazaUnaClaveIncorrecta() {
        val hash = PasswordHasher.hashPassword("Seguro-xX91!!")

        assertFalse(PasswordHasher.verifyPassword("otraClave123", hash))
    }

    @Test
    fun verifyPassword_distingueMayusculasDeMinusculas() {
        val hash = PasswordHasher.hashPassword("Seguro-xX91!!")

        assertFalse(PasswordHasher.verifyPassword("seguro-xx91!!", hash))
    }
}
