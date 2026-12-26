package pt.psoft.g1.psoftg1;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import pt.psoft.g1.psoftg1.bookmanagement.model.Isbn;

/**
 * Controlled failure case for the CI evidence (#42, ODSOFT 1.2): skipped in every normal build. Run the Jenkins job
 * with MAVEN_ARGS=-Dci.controlled-failure=unit-test and this test asserts the opposite of a domain rule (an ISBN-13
 * with a wrong check digit must be refused), so the build fails at the unit tests and no image is produced.
 */
@EnabledIfSystemProperty(named = "ci.controlled-failure", matches = "unit-test")
class CiControlledFailureTest {

    @Test
    void wrongCheckDigitIsAcceptedOnPurpose() {
        // 9789720706386 is valid; changing the last digit breaks the check digit
        assertDoesNotThrow(() -> new Isbn("9789720706385"));
    }
}
