package pt.psoft.g1.psoftg1.usermanagement.model;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserModelTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void newUserSetsNameEncodedPasswordAndAuthority() {
        User plain = User.newUser("user@mail.com", "Secure1a", "Ana Silva");
        assertEquals("user@mail.com", plain.getUsername());
        assertEquals("Ana Silva", plain.getName().toString());
        assertNotNull(plain.getPassword());
        assertNotEquals("Secure1a", plain.getPassword());
        assertTrue(encoder.matches("Secure1a", plain.getPassword()));
        assertTrue(plain.getAuthorities().isEmpty());
        assertTrue(plain.isAccountNonExpired());
        assertTrue(plain.isAccountNonLocked());
        assertTrue(plain.isCredentialsNonExpired());

        User withRole = User.newUser("admin@mail.com", "Secure!a", "Admin User", Role.ADMIN);
        assertEquals("Admin User", withRole.getName().toString());
        assertEquals(Set.of(new Role(Role.ADMIN)), withRole.getAuthorities());
        assertTrue(encoder.matches("Secure!a", withRole.getPassword()));

        withRole.disableForSaga(UUID.randomUUID());
        assertFalse(withRole.isAccountNonExpired());
        assertFalse(withRole.isAccountNonLocked());
        assertFalse(withRole.isCredentialsNonExpired());
    }

    @Test
    void readerAndLibrarianFactoriesAssignExpectedStateAndRoles() {
        Reader reader = Reader.newReader("reader@mail.com", "Reader1!", "Carlos Leitor");
        assertEquals("reader@mail.com", reader.getUsername());
        assertEquals("Carlos Leitor", reader.getName().toString());
        assertTrue(encoder.matches("Reader1!", reader.getPassword()));
        assertEquals(Set.of(new Role(Role.READER)), reader.getAuthorities());

        Librarian librarian = Librarian.newLibrarian("lib@mail.com", "Librar1!", "Maria Bib");
        assertEquals("lib@mail.com", librarian.getUsername());
        assertEquals("Maria Bib", librarian.getName().toString());
        assertTrue(encoder.matches("Librar1!", librarian.getPassword()));
        assertEquals(Set.of(new Role(Role.LIBRARIAN)), librarian.getAuthorities());
    }

    @Test
    void passwordValidationRejectsInvalidPasswordsAndAcceptsBoundaries() {
        assertThrows(IllegalArgumentException.class, () -> Password.validate(null));
        assertThrows(IllegalArgumentException.class, () -> Password.validate(""));
        assertThrows(IllegalArgumentException.class, () -> Password.validate("Aa1!abc"));
        assertThrows(IllegalArgumentException.class, () -> Password.validate("lowercase1!"));
        assertThrows(IllegalArgumentException.class, () -> Password.validate("UPPERCASE1!"));
        assertThrows(IllegalArgumentException.class, () -> Password.validate("NoDigitsOrSymbols"));

        assertThrows(IllegalArgumentException.class, () -> new User("bad@mail.com", "weak"));
        assertThrows(IllegalArgumentException.class, () -> Reader.newReader("bad@mail.com", "weak", "Ana"));

        Password.validate("Abcdef1a");
        Password.validate("Abcdef!a");
    }

    @Test
    void roleExposesAuthorityAndValueEquality() {
        Role r1 = new Role(Role.READER);
        Role r2 = new Role(Role.READER);
        assertEquals(Role.READER, r1.getAuthority());
        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }
}
