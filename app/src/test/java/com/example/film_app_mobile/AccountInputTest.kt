package com.example.film_app_mobile

import com.example.film_app_mobile.components.*
import org.junit.Assert.*
import org.junit.Test

class AccountInputTest {
    @Test
    fun newPasswordUsesUtf16AndPreservesSpaces() {
        assertTrue(validPassword(" a1" + "😀".repeat(10) + " "))
        assertFalse(validPassword(" a1" + "😀".repeat(11)))
        assertFalse(validPassword("passwordX"))
        assertFalse(validPassword("12345678"))
        assertFalse(validPassword("abc123Яя"))
        assertEquals(" abc123 ", newPasswordInput(" яabc123 "))
        assertEquals("a".repeat(23), newPasswordInput("a".repeat(23) + "😀"))
    }

    @Test
    fun loginFiltersPasteAndLimitsLength() {
        assertEquals("AB_c.-42", loginInput(" AB_яс.-42 ".replace('с', 'c')))
        assertEquals(32, loginInput("a".repeat(60)).length)
    }
}
