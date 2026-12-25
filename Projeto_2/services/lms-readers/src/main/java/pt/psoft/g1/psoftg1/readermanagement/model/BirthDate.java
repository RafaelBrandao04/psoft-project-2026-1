package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;

@Embeddable
@NoArgsConstructor
public class BirthDate {

    public static final int DEFAULT_MINIMUM_AGE = 12;
    private static final String DATE_FORMAT_REGEX = "\\d{4}-\\d{2}-\\d{2}";

    @Getter
    @Column(nullable = false, updatable = false)
    @Temporal(TemporalType.DATE)
    private LocalDate birthDate;

    @Transient
    private int minimumAge = DEFAULT_MINIMUM_AGE;

    public BirthDate(int year, int month, int day) {
        this(year, month, day, DEFAULT_MINIMUM_AGE);
    }

    public BirthDate(int year, int month, int day, int minimumAge) {
        this.minimumAge = minimumAge >= 0 ? minimumAge : DEFAULT_MINIMUM_AGE;
        setBirthDate(year, month, day);
    }

    public BirthDate(String birthDate) {
        this(birthDate, DEFAULT_MINIMUM_AGE);
    }

    public BirthDate(String birthDate, int minimumAge) {
        if (birthDate == null || !birthDate.matches(DATE_FORMAT_REGEX)) {
            throw new IllegalArgumentException("Provided birth date is not in a valid format. Use yyyy-MM-dd");
        }
        this.minimumAge = minimumAge >= 0 ? minimumAge : DEFAULT_MINIMUM_AGE;
        String[] dateParts = birthDate.split("-");
        int year = Integer.parseInt(dateParts[0]);
        int month = Integer.parseInt(dateParts[1]);
        int day = Integer.parseInt(dateParts[2]);
        setBirthDate(year, month, day);
    }

    private void setBirthDate(int year, int month, int day) {
        LocalDate minimumAgeDate = LocalDate.now().minusYears(this.minimumAge);
        LocalDate userDate = LocalDate.of(year, month, day);
        if (userDate.isAfter(minimumAgeDate)) {
            throw new AccessDeniedException("User must be, at least, " + this.minimumAge + " years old");
        }
        this.birthDate = userDate;
    }

    @Override
    public String toString() {
        return String.format("%d-%d-%d",
                this.birthDate.getYear(), this.birthDate.getMonthValue(), this.birthDate.getDayOfMonth());
    }
}
