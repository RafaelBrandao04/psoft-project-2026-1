package pt.psoft.g1.psoftg1.bookmanagement.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.model.Bio;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;

/**
 * Boundary values that the supplied tests did not exercise, written from the mutants PIT left alive (#42, ODSOFT 1.3):
 * the only valid ISBN-10 under test ended in 0, which hides arithmetic mutants, and no test used a length exactly at
 * the limit, which hides the boundary mutants of the value objects.
 */
class CatalogueValueBoundariesTest {

    @Test
    void validIsbn10WithNonZeroCheckDigitsAreAccepted() {
        assertEquals("0306406152", new Isbn("0306406152").toString());
        assertEquals("080442957X", new Isbn("080442957X").toString());
    }

    @Test
    void isbn10WithWrongCheckDigitIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Isbn("0306406153"));
        assertThrows(IllegalArgumentException.class, () -> new Isbn("0804429579"));
    }

    @Test
    void isbn13WhoseCheckDigitIsZeroIsAccepted() {
        assertDoesNotThrow(() -> new Isbn("9789720706300"));
        assertThrows(IllegalArgumentException.class, () -> new Isbn("9789720706301"));
    }

    @Test
    void titleAcceptsExactly128Characters() {
        assertEquals(128, new Title("t".repeat(128)).toString().length());
        assertThrows(IllegalArgumentException.class, () -> new Title("t".repeat(129)));
    }

    @Test
    void descriptionAcceptsExactly4096Characters() {
        assertDoesNotThrow(() -> new Description("d".repeat(4096)));
        assertThrows(IllegalArgumentException.class, () -> new Description("d".repeat(4097)));
    }

    @Test
    void bioAcceptsExactly4096Characters() {
        assertDoesNotThrow(() -> new Bio("b".repeat(4096)));
        assertThrows(IllegalArgumentException.class, () -> new Bio("b".repeat(4097)));
    }

    @Test
    void genreAcceptsExactly100Characters() {
        assertEquals(100, new Genre("g".repeat(100)).getGenre().length());
        assertThrows(IllegalArgumentException.class, () -> new Genre("g".repeat(101)));
    }

    @Test
    void constructedBookKeepsEveryValueItWasGiven() {
        Genre genre = new Genre("Romance");
        Author author = new Author("Eça de Queirós", "Romancista português", null);

        Book book = new Book("9789720706386", "Os Maias", "Episódios da vida romântica", genre, List.of(author),
                "maias.jpg");

        assertEquals("9789720706386", book.getIsbn());
        assertEquals("Os Maias", book.getTitle().toString());
        assertEquals("Episódios da vida romântica", book.getDescription());
        assertSame(genre, book.getGenre());
        assertEquals(List.of(author), book.getAuthors());
        assertEquals("maias.jpg", book.getPhoto().getPhotoFile());
    }

    @Test
    void bookWithoutDescriptionOrPhotoKeepsThemEmpty() {
        Book book = new Book("9789720706386", "Os Maias", null, new Genre("Romance"),
                List.of(new Author("Eça de Queirós", "Romancista português", null)), null);

        assertNull(book.getDescription());
        assertNull(book.getPhoto());
    }
}
