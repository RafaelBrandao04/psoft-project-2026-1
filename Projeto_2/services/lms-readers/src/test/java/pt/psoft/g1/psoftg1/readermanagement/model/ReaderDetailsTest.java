package pt.psoft.g1.psoftg1.readermanagement.model;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.readermanagement.services.UpdateReaderRequest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReaderDetailsTest {

    private ReaderDetails newSampleReader(List<String> interests) {
        return new ReaderDetails(
                1,
                "ana@mail.com",
                "Ana Silva",
                "1998-05-10",
                "912345678",
                true,
                true,
                false,
                null,
                interests,
                12);
    }

    @Test
    void createsReaderWithBackendGeneratedUuidAndActiveStatus() {
        ReaderDetails reader = newSampleReader(List.of("Sci-Fi", "Romance", "Sci-Fi"));

        assertNotNull(reader.getId());
        assertEquals(LocalDate.now().getYear() + "/1", reader.getReaderNumber());
        assertEquals("ana@mail.com", reader.getUsername());
        assertEquals("Ana Silva", reader.getFullName());
        assertEquals("912345678", reader.getPhoneNumber());
        assertEquals(ReaderMembershipStatus.ACTIVE, reader.getMembershipStatus());
        assertFalse(reader.isBlockedForLending());
        assertEquals(List.of("Sci-Fi", "Romance"), reader.getInterestList());
    }

    @Test
    void rejectsReaderWithoutGdprOrUnderMinimumAgeOrInvalidPhone() {
        assertThrows(IllegalArgumentException.class, () -> new ReaderDetails(
                1, "a@mail.com", "Ana", "1998-05-10", "912345678", false, false, false, null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ReaderDetails(
                1, "a@mail.com", "Ana", "1998-05-10", "123456789", true, false, false, null, List.of()));
        String tooYoungDate = LocalDate.now().minusYears(5).toString();
        assertThrows(AccessDeniedException.class, () -> new ReaderDetails(
                1, "a@mail.com", "Ana", tooYoungDate, "912345678", true, false, false, null, List.of(), 12));
    }

    @Test
    void rf1ConsolidatesAndRevertsGenreInterestsWithoutDuplicates() {
        ReaderDetails reader = newSampleReader(List.of("Sci-Fi", "Romance"));

        assertTrue(reader.consolidateInterestGenre("Sci-Fi", "Ficção Científica"));
        assertEquals(List.of("Ficção Científica", "Romance"), reader.getInterestList());

        reader.revertInterestGenre("Sci-Fi", "Ficção Científica", false);
        assertTrue(reader.hasInterest("Sci-Fi"));
        assertFalse(reader.hasInterest("Ficção Científica"));

        // Returns false and leaves interests untouched when source genre is absent or equal to target
        ReaderDetails unaffectedReader = newSampleReader(List.of("Romance", "História"));
        assertFalse(unaffectedReader.consolidateInterestGenre("Sci-Fi", "Ficção Científica"));
        assertEquals(List.of("Romance", "História"), unaffectedReader.getInterestList());
        assertFalse(unaffectedReader.consolidateInterestGenre("Romance", "Romance"));

        // Deduplicates when target genre was already present
        ReaderDetails readerWithBoth = newSampleReader(List.of("Sci-Fi", "Ficção Científica"));
        assertTrue(readerWithBoth.consolidateInterestGenre("Sci-Fi", "Ficção Científica"));
        assertEquals(List.of("Ficção Científica"), readerWithBoth.getInterestList());

        readerWithBoth.revertInterestGenre("Sci-Fi", "Ficção Científica", true);
        assertTrue(readerWithBoth.hasInterest("Sci-Fi"));
        assertTrue(readerWithBoth.hasInterest("Ficção Científica"));
    }

    @Test
    void revertInterestGenreKeepsOtherInterestsAndDoesNotDuplicateSource() {
        ReaderDetails reader = newSampleReader(List.of("Romance", "Sci-Fi"));
        assertTrue(reader.consolidateInterestGenre("Sci-Fi", "Ficção Científica"));
        reader.revertInterestGenre("Sci-Fi", "Ficção Científica", false);
        assertEquals(List.of("Romance", "Sci-Fi"), reader.getInterestList());

        // A repeated compensation changes nothing
        reader.revertInterestGenre("Sci-Fi", "Ficção Científica", false);
        assertEquals(List.of("Romance", "Sci-Fi"), reader.getInterestList());
    }

    @Test
    void birthDateAcceptsExactMinimumAgeAndRejectsOneDayYounger() {
        LocalDate exactTwelveYears = LocalDate.now().minusYears(12);
        BirthDate exactBoundary = new BirthDate(exactTwelveYears.toString(), 12);
        assertEquals(exactTwelveYears, exactBoundary.getBirthDate());

        LocalDate oneDayTooYoung = exactTwelveYears.plusDays(1);
        assertThrows(AccessDeniedException.class, () -> new BirthDate(oneDayTooYoung.toString(), 12));
    }

    @Test
    void rf2TransitionsMembershipLifecycleAndPreventsInvalidTransitions() {
        ReaderDetails reader = newSampleReader(List.of("Romance"));

        UpdateReaderRequest patch = new UpdateReaderRequest();
        patch.setFullName("New Name");

        assertThrows(ConflictException.class, reader::completeClosure);

        reader.requestClosure();
        assertEquals(ReaderMembershipStatus.PENDING_CLOSURE, reader.getMembershipStatus());
        assertThrows(ConflictException.class, reader::requestClosure);
        assertThrows(ConflictException.class, () -> reader.applyPatch(0L, patch, null, null, 12));

        reader.cancelClosure();
        assertEquals(ReaderMembershipStatus.ACTIVE, reader.getMembershipStatus());

        reader.requestClosure();
        reader.completeClosure();
        assertEquals(ReaderMembershipStatus.CLOSED, reader.getMembershipStatus());
        assertThrows(ConflictException.class, reader::requestClosure);
        assertThrows(ConflictException.class, () -> reader.applyPatch(0L, patch, null, null, 12));
    }

    @Test
    void rf3BlocksAndConditionallyUnblocksOnlyForOwningSaga() {
        ReaderDetails reader = newSampleReader(List.of("Romance"));
        UUID sagaA = UUID.randomUUID();
        UUID sagaB = UUID.randomUUID();

        assertTrue(reader.blockForLending(sagaA, "Lost copy"));
        assertTrue(reader.isBlockedForLending());
        assertEquals(Set.of(sagaA), reader.getBlockingSagaIds());
        assertFalse(reader.blockForLending(sagaA, "Same saga again"));

        // Saga Rule #5: unrelated saga must not undo another saga's block
        assertFalse(reader.unblockIfBlockedBySaga(sagaB));
        assertTrue(reader.isBlockedForLending());

        // Owning saga cleanly compensates
        assertTrue(reader.unblockIfBlockedBySaga(sagaA));
        assertFalse(reader.isBlockedForLending());
        assertNull(reader.getBlockedReason());
        assertTrue(reader.getBlockingSagaIds().isEmpty());
    }

    @Test
    void rf3ReaderStaysBlockedWhileAnotherLossSagaHoldsItsBlock() {
        ReaderDetails reader = newSampleReader(List.of("Romance"));
        UUID sagaA = UUID.randomUUID();
        UUID sagaB = UUID.randomUUID();
        assertTrue(reader.blockForLending(sagaA, "Lost copy A"));
        assertTrue(reader.blockForLending(sagaB, "Lost copy B"));

        assertTrue(reader.unblockIfBlockedBySaga(sagaA));
        assertTrue(reader.isBlockedForLending());
        assertEquals("Lost copy B", reader.getBlockedReason());

        assertTrue(reader.unblockIfBlockedBySaga(sagaB));
        assertFalse(reader.isBlockedForLending());
    }

    @Test
    void applyPatchSyncIdentityAndValueObjectBoundariesWorkAsExpected() {
        ReaderDetails reader = newSampleReader(List.of("Romance"));
        UpdateReaderRequest patch = new UpdateReaderRequest();
        patch.setUsername("ana.new@mail.com");
        patch.setFullName("Ana Maria Silva");
        patch.setBirthDate("1997-04-20");
        patch.setPhoneNumber("221234567");
        patch.setMarketing(false);
        patch.setThirdParty(true);

        reader.applyPatch(0L, patch, "photo.png", List.of("História"), 12);
        assertEquals("ana.new@mail.com", reader.getUsername());
        assertEquals("Ana Maria Silva", reader.getFullName());
        assertEquals("1997-4-20", reader.getBirthDate().toString());
        assertEquals("221234567", reader.getPhoneNumber());
        assertFalse(reader.isMarketingConsent());
        assertTrue(reader.isThirdPartySharingConsent());
        assertEquals("photo.png", reader.getPhotoURI());
        assertEquals(List.of("História"), reader.getInterestList());

        Instant syncedAt = Instant.now();
        assertTrue(reader.syncIdentity("ana.sync@mail.com", "Ana Sincronizada", syncedAt));
        assertEquals("ana.sync@mail.com", reader.getUsername());
        assertFalse(reader.syncIdentity("ana.sync@mail.com", "Ana Sincronizada", syncedAt), "nothing new");
        assertFalse(reader.syncIdentity("ana.old@mail.com", "Ana Antiga", syncedAt.minusSeconds(1)), "older event");
        assertEquals("Ana Sincronizada", reader.getFullName());

        reader.removePhoto(0L);
        assertNull(reader.getPhotoURI());

        assertThrows(IllegalArgumentException.class, () -> new ReaderNumber(2026, 0));
        assertThrows(IllegalArgumentException.class, () -> new BirthDate("1998/05/10"));
        assertThrows(IllegalArgumentException.class, () -> new PhoneNumber("91234567a"));
        assertEquals("2026/42", new ReaderNumber(2026, 42).toString());
    }
}
