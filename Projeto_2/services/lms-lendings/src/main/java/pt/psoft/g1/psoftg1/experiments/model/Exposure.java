package pt.psoft.g1.psoftg1.experiments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * A reader who saw a variant in a run, and what happened next. One row per reader: the reader is the unit that was
 * assigned, so it is also the unit that is counted. Written only by the updates of the repository, which are safe with
 * several replicas.
 */
@Entity(name = "ExperimentExposure")
@Table(name = "experiment_exposures",
        indexes = @Index(name = "ix_exposures_run", columnList = "experiment, run, variant"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exposure {

    /** "experiment#run:reader" */
    @Id
    @Column(length = 128)
    private String id;

    @Column(nullable = false, length = 64)
    private String experiment;

    @Column(nullable = false)
    private int run;

    @Column(name = "reader_number", nullable = false, length = 32)
    private String readerNumber;

    /** The group. In an A/A test the group B is also served A. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 1)
    private Variant variant;

    @Column(name = "first_shown_at", nullable = false)
    private Instant firstShownAt;

    @Column(name = "last_shown_at", nullable = false)
    private Instant lastShownAt;

    @Column(nullable = false)
    private int views;

    /** The items of the last answer, as ",x,y,z,". */
    @Column(nullable = false, length = 512)
    private String shown;

    /** Lendings of any book after the first view. */
    @Column(nullable = false)
    private int lendings;

    @Column(name = "converted_at")
    private Instant convertedAt;

    @Column(name = "converted_item", length = 64)
    private String convertedItem;

    public static String id(ExperimentRun run, String readerNumber) {
        return run.getId() + ":" + readerNumber;
    }

    public static String shown(List<String> items) {
        return "," + String.join(",", items) + ",";
    }
}
