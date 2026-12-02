package org.codebench.composewebapp.data.auth

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AuthValidationTest {
    @Test
    fun acceptsEmailWithSurroundingSpaces() {
        assertNull(emailError(" person@example.com "))
    }

    @Test
    fun rejectsInvalidEmail() {
        assertNotNull(emailError("example.com"))
        assertNotNull(emailError(""))
    }

    @Test
    fun loginRequiresPasswordWithoutApplyingRegistrationRules() {
        assertNotNull(passwordError(""))
        assertNull(passwordError("1234567"))
    }

    @Test
    fun registrationRequiresAllIdentityPasswordRules() {
        listOf("Aa1!", "12345678", "abcdefgh1!", "ABCDEFGH1!", "Abcdefgh!", "Abcdefg1").forEach {
            assertNotNull(registrationPasswordError(it), it)
        }
        assertNull(registrationPasswordError("Abcdef1!"))
    }

    @Test
    fun registrationShowsIdentityValidationDetails() {
        val message =
            registrationError(
                """{"errors":{"PasswordRequiresUpper":["An uppercase letter is required."],"PasswordRequiresDigit":["A digit is required."]}}"""
            )
        assertContains(message, "заглавную латинскую букву")
        assertContains(message, "цифру")
    }

    @Test
    fun registrationShowsPlainValidationDetails() {
        val message = registrationError("""{"errors":["Требуются имя и фамилия."]}""")
        assertContains(message, "Требуются имя и фамилия.")
    }
}
