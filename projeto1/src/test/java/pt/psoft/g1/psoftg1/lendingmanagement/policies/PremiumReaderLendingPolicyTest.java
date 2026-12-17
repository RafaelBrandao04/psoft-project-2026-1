package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.configuration.LendingPolicyProperties;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;
import pt.psoft.g1.psoftg1.shared.model.Name;
import pt.psoft.g1.psoftg1.usermanagement.model.Reader;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PremiumReaderLendingPolicyTest {

    private PremiumReaderLendingPolicy policy;
    private LendingPolicyProperties properties;
    private Book book;

    @BeforeEach
    void setUp() {
        properties = new LendingPolicyProperties();
        policy = new PremiumReaderLendingPolicy(properties);

        // Dummy: PremiumReaderLendingPolicy never invokes methods on Book
        book = Mockito.mock(Book.class);
    }

    private ReaderDetails createReaderStub(String username, String fullName) {
        Reader reader = Mockito.mock(Reader.class);
        Name name = Mockito.mock(Name.class);
        when(name.toString()).thenReturn(fullName);
        when(reader.getUsername()).thenReturn(username);
        when(reader.getName()).thenReturn(name);

        ReaderDetails rd = Mockito.mock(ReaderDetails.class);
        when(rd.getReader()).thenReturn(reader);
        return rd;
    }

    @Test
    @DisplayName("Premium policy applies when reader username or name reflects premium/academic status")
    void testIsApplicable() {
        ReaderDetails rd1 = createReaderStub("maria.premium@example.com", "Maria Santos");
        assertTrue(policy.isApplicable(rd1, book));

        ReaderDetails rd2 = createReaderStub("carlos@isep.ipp.pt", "Professor Carlos Silva");
        assertTrue(policy.isApplicable(rd2, book));

        ReaderDetails rd3 = createReaderStub("antonio@example.com", "António Pereira");
        assertFalse(policy.isApplicable(rd3, book));

        assertFalse(policy.isApplicable(null, book));
    }

    @Test
    @DisplayName("Premium policy returns expected defaults: duration 30, max 5 books, fine 100, priority 20")
    void testPolicyDefaults() {
        assertEquals("PREMIUM", policy.getPolicyName());
        assertEquals(30, policy.getLendingDurationInDays());
        assertEquals(5, policy.getMaxSimultaneousLendings());
        assertEquals(100, policy.getFineValuePerDayInCents());
        assertEquals(20, policy.getPriority());
    }

    @Test
    @DisplayName("BVA Boundary: Premium reader can borrow up to 4 books without error; 5 or more throws LendingForbiddenException")
    void testValidateCanLendBoundaries() {
        ReaderDetails rd = Mockito.mock(ReaderDetails.class);

        List<Lending> fourLendings = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Lending l = Mockito.mock(Lending.class);
            when(l.getDaysDelayed()).thenReturn(0);
            fourLendings.add(l);
        }

        // 4 books (N-1) -> allowed
        assertDoesNotThrow(() -> policy.validateCanLend(rd, book, fourLendings));

        // 5 books (boundary N) -> forbidden
        Lending fifth = Mockito.mock(Lending.class);
        when(fifth.getDaysDelayed()).thenReturn(0);
        fourLendings.add(fifth);
        assertThrows(LendingForbiddenException.class, () -> policy.validateCanLend(rd, book, fourLendings));
    }

    @Test
    @DisplayName("Overdue book blocks lending even for premium readers")
    void testValidateCanLendOverdue() {
        ReaderDetails rd = Mockito.mock(ReaderDetails.class);

        Lending overdue = Mockito.mock(Lending.class);
        when(overdue.getDaysDelayed()).thenReturn(1);

        assertThrows(LendingForbiddenException.class, () -> policy.validateCanLend(rd, book, List.of(overdue)));
    }
}
