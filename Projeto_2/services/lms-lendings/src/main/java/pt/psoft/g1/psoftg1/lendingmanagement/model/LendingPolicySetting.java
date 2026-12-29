package pt.psoft.g1.psoftg1.lendingmanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Locale;

/**
 * What a librarian changed in the lending policies while the system runs: a dynamic policy, or the new parameters of
 * the Standard or the Adaptive one. P1 kept this in memory; here every replica has to apply the same policies, and a
 * restart cannot lose them.
 */
@Entity
@Table(name = "lending_policy_settings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LendingPolicySetting {

    public static final int MAX_NAME_LENGTH = 32;

    /** Upper case: the names do not distinguish case (P1). */
    @Id
    @Column(name = "policy_key", length = 64)
    private String key;

    @Column(name = "policy_name", nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(length = 512)
    private String description;

    @Column(name = "duration_in_days", nullable = false)
    private int durationInDays;

    @Column(name = "max_active_lendings", nullable = false)
    private int maxActiveLendings;

    @Column(name = "fine_per_day_cents", nullable = false)
    private int fineValuePerDayInCents;

    @Column(nullable = false)
    private int priority;

    @Column(name = "criteria_min_active")
    private Integer criteriaMinActive;

    @Column(name = "criteria_max_active")
    private Integer criteriaMaxActive;

    @Column(name = "criteria_reader_keyword", length = 128)
    private String criteriaReaderKeyword;

    @Column(name = "criteria_book_genre", length = 128)
    private String criteriaBookGenre;

    public LendingPolicySetting(String name, String description, int priority) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Policy name is required");
        }
        this.name = name.trim();
        if (this.name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Policy name has at most " + MAX_NAME_LENGTH + " characters");
        }
        this.key = keyOf(name);
        this.description = description;
        this.priority = priority;
    }

    public static String keyOf(String name) {
        return name == null ? "" : name.trim().toUpperCase(Locale.ROOT);
    }

    public void changeParameters(int newDurationInDays, int newMaxActiveLendings, int newFineInCents) {
        this.durationInDays = newDurationInDays;
        this.maxActiveLendings = newMaxActiveLendings;
        this.fineValuePerDayInCents = newFineInCents;
    }

    public void applyOnlyTo(Integer minActive, Integer maxActive, String readerKeyword, String bookGenre) {
        this.criteriaMinActive = minActive;
        this.criteriaMaxActive = maxActive;
        this.criteriaReaderKeyword = readerKeyword;
        this.criteriaBookGenre = bookGenre;
    }
}
