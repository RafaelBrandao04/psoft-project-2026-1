package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.bookmanagement.model.Title;
import pt.psoft.g1.psoftg1.configuration.LendingPolicyProperties;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class ShortTermLendingPolicyTest {

    private ShortTermLendingPolicy policy;
    private LendingPolicyProperties properties;
    private ReaderDetails readerDetails;

    @BeforeEach
    void setUp() {
        properties = new LendingPolicyProperties();
        properties.getShortTerm().setMaxSimultaneousLendings(1);
        policy = new ShortTermLendingPolicy(properties);

        // Dummy: ShortTermLendingPolicy never reads ReaderDetails
        readerDetails = Mockito.mock(ReaderDetails.class);
    }

    private Book createBookStub(String genreName, String titleText) {
        Genre genre = Mockito.mock(Genre.class);
        when(genre.getGenre()).thenReturn(genreName);
        Title title = Mockito.mock(Title.class);
        when(title.toString()).thenReturn(titleText);

        Book book = Mockito.mock(Book.class);
        when(book.getGenre()).thenReturn(genre);
        when(book.getTitle()).thenReturn(title);
        return book;
    }

    @Test
    @DisplayName("ShortTerm policy applies when book genre or title matches reference / short-term criteria")
    void testIsApplicable() {
        Book referenceBook = createBookStub("Reference", "Enciclopédia Geral");
        assertTrue(policy.isApplicable(readerDetails, referenceBook));

        Book shortTermByTitle = createBookStub("Informática", "Guia de Referência Rápida");
        assertTrue(policy.isApplicable(readerDetails, shortTermByTitle));

        Book regularBook = createBookStub("Romance", "Memorial do Convento");
        assertFalse(policy.isApplicable(readerDetails, regularBook));

        assertFalse(policy.isApplicable(readerDetails, null));
    }

    @Test
    @DisplayName("ShortTerm policy applies when reader already has 3 or more active lendings (borrowing 4th book)")
    void testApplicableOnHighActiveLendings() {
        Book regularBook = createBookStub("Romance", "Memorial do Convento");

        Lending l1 = Mockito.mock(Lending.class);
        Lending l2 = Mockito.mock(Lending.class);
        Lending l3 = Mockito.mock(Lending.class);

        // 2 active books -> not applicable for regular book
        assertFalse(policy.isApplicable(readerDetails, regularBook, List.of(l1, l2)));

        // 3 active books -> applicable (borrowing 4th book)
        assertTrue(policy.isApplicable(readerDetails, regularBook, List.of(l1, l2, l3)));
    }

    @Test
    @DisplayName("ShortTerm policy defaults and runtime updates")
    void testPolicyDefaultsAndRuntimeUpdates() {
        assertEquals("SHORT_TERM", policy.getPolicyName());
        assertEquals(7, policy.getLendingDurationInDays());
        assertEquals(1, policy.getMaxSimultaneousLendings());
        assertEquals(400, policy.getFineValuePerDayInCents());

        policy.setLendingDurationInDays(10);
        assertEquals(10, policy.getLendingDurationInDays());
    }

    @Test
    @DisplayName("BVA Boundary: Reader with 1 short-term book cannot exceed max simultaneous limit")
    void testValidateCanLendBoundaries() {
        Book refBook = Mockito.mock(Book.class);

        // 0 books currently borrowed -> allowed
        assertDoesNotThrow(() -> policy.validateCanLend(readerDetails, refBook, List.of()));

        // 1 book already borrowed -> forbidden (limit is 1 in setUp)
        Lending l1 = Mockito.mock(Lending.class);
        when(l1.getDaysDelayed()).thenReturn(0);

        assertThrows(LendingForbiddenException.class, () -> policy.validateCanLend(readerDetails, refBook, List.of(l1)));
    }
}
