package com.liasse.mobile.model.goodreads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GoodreadsParserTest {
    @Test
    fun `full Goodreads row is read`() {
        val export = parse(
            "\uFEFFBook Id,Title,Author,Author l-f,Additional Authors,ISBN,ISBN13,My Rating,Average Rating," +
                "Publisher,Binding,Number of Pages,Year Published,Original Publication Year,Date Read,Date Added," +
                "Bookshelves,Bookshelves with positions,Exclusive Shelf,My Review,Spoiler,Private Notes,Read Count," +
                "Owned Copies\r\n" +
                "5907,\"The Hobbit, or There and Back Again\",J.R.R.  Tolkien,\"Tolkien, J.R.R.\",," +
                "\"=\"\"0618260307\"\"\",\"=\"\"9780618260300\"\"\",5,4.29,Houghton Mifflin,Paperback,366,2002,1937," +
                "2024/03/09,2023/12/1,\"favorites, fantasy\",\"favorites (#1), fantasy (#2)\",read," +
                "\"Loved it.<br/>\"\"Riddles\"\" &amp; <i>rings</i>,\nagain\",,Lent to Sam,1,0\r\n",
        )

        assertEquals(
            GoodreadsBook(
                id = "5907",
                title = "The Hobbit, or There and Back Again",
                author = "J.R.R. Tolkien",
                shelf = GoodreadsShelf.READ,
                tags = listOf("favorites", "fantasy"),
                rating = 5,
                pages = 366,
                dateRead = LocalDate.of(2024, 3, 9),
                dateAdded = LocalDate.of(2023, 12, 1),
                review = "Loved it.\n\"Riddles\" & rings,\nagain",
                privateNotes = "Lent to Sam",
            ),
            export?.books?.single(),
        )
        assertEquals(0, export?.unreadableRows)
    }

    @Test
    fun `empty values are left out`() {
        val book = parse("$HEADER\n1,Dune,Frank Herbert,to-read,0,,,").orFail().books.single()

        assertNull(book.rating)
        assertNull(book.pages)
        assertNull(book.dateRead)
        assertNull(book.review)
    }

    @Test
    fun `custom shelf counts as read only with a read date`() {
        val books = parse(
            "$HEADER\n1,Dune,Frank Herbert,abandoned,0,,,\n2,Emma,Jane Austen,classics,0,,2024/01/02,",
        ).orFail().books

        assertEquals(listOf(GoodreadsShelf.TO_READ, GoodreadsShelf.READ), books.map { it.shelf })
    }

    @Test
    fun `rows without a title are counted as unreadable`() {
        val export = parse("$HEADER\n1,,Frank Herbert,read,0,,,\n\n2,Emma,Jane Austen,read,0,,,\n").orFail()

        assertEquals(listOf("Emma"), export.books.map { it.title })
        assertEquals(1, export.unreadableRows)
    }

    @Test
    fun `angle brackets that are not formatting stay in a review`() {
        val book = parse("$HEADER\n1,Dune,Frank Herbert,read,0,,,I <3 this & 1 < 2").orFail().books.single()

        assertEquals("I <3 this & 1 < 2", book.review)
    }

    @Test
    fun `other files are not a Goodreads export`() {
        assertNull(parse(""))
        assertNull(parse("name,amount\nCoffee,3"))
        assertNull(parse("\u0000\u0001\u0002"))
    }

    @Test
    fun `file cut off inside a quoted field is rejected`() {
        assertNull(parse("$HEADER\n1,Dune,Frank Herbert,read,0,,,\"Great but"))
    }

    private fun parse(csv: String) = GoodreadsParser.parse(csv.reader())

    private fun GoodreadsExport?.orFail() = requireNotNull(this)

    private companion object {
        const val HEADER = "Book Id,Title,Author,Exclusive Shelf,My Rating,Number of Pages,Date Read,My Review"
    }
}
