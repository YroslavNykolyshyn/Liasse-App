package com.liasse.mobile.model.isbn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IsbnValidatorTest {

    @Test
    fun `valid ISBN-13 is accepted`() {
        val result = IsbnValidator.validate("9780306406157")

        assertEquals(IsbnValidation.Valid(Isbn("9780306406157")), result)
    }

    @Test
    fun `hyphens and spaces are ignored`() {
        assertEquals("9780306406157", IsbnValidator.parse("978-0-306 40615-7")?.isbn13)
    }

    @Test
    fun `ISBN-13 with wrong check digit is rejected`() {
        assertEquals(IsbnValidation.InvalidChecksum, IsbnValidator.validate("9780306406158"))
    }

    @Test
    fun `EAN-13 outside the book prefixes is not an ISBN`() {
        assertEquals(IsbnValidation.NotAnIsbn, IsbnValidator.validate("4006381333931"))
    }

    @Test
    fun `EAN-8 is not an ISBN`() {
        assertEquals(IsbnValidation.NotAnIsbn, IsbnValidator.validate("96385074"))
    }

    @Test
    fun `valid ISBN-10 is converted to ISBN-13`() {
        assertEquals("9780306406157", IsbnValidator.parse("0306406152")?.isbn13)
    }

    @Test
    fun `ISBN-10 with X check digit is accepted in any case`() {
        assertEquals("9780804429573", IsbnValidator.parse("080442957x")?.isbn13)
    }

    @Test
    fun `ISBN-10 with wrong check digit is rejected`() {
        assertEquals(IsbnValidation.InvalidChecksum, IsbnValidator.validate("0306406153"))
    }

    @Test
    fun `malformed input is an invalid format`() {
        assertEquals(IsbnValidation.InvalidFormat, IsbnValidator.validate("978030640"))
        assertEquals(IsbnValidation.InvalidFormat, IsbnValidator.validate("abc"))
        assertEquals(IsbnValidation.InvalidFormat, IsbnValidator.validate("03064X6152"))
    }

    @Test
    fun `ISBN-10 is derived only for 978 prefix`() {
        assertEquals("0306406152", IsbnValidator.parse("9780306406157")?.isbn10)
        assertNull(IsbnValidator.parse("9791032305690")?.isbn10)
    }

    @Test
    fun `checksum helpers`() {
        assertTrue(IsbnValidator.isValidIsbn13("9791032305690"))
        assertFalse(IsbnValidator.isValidIsbn13("979103230569"))
        assertTrue(IsbnValidator.isValidIsbn10("080442957X"))
        assertFalse(IsbnValidator.isValidIsbn10("0804429570"))
    }
}
