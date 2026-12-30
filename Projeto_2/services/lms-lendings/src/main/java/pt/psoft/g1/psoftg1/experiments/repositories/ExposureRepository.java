package pt.psoft.g1.psoftg1.experiments.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.experiments.model.Exposure;
import pt.psoft.g1.psoftg1.experiments.model.Variant;

import java.time.Instant;
import java.util.List;

/** Each write is one statement, so simultaneous requests of the same reader in two replicas lose nothing. */
public interface ExposureRepository extends JpaRepository<Exposure, String> {

    @Modifying
    @Query(nativeQuery = true, value = "insert into experiment_exposures (id, experiment, run, reader_number, variant, "
            + "first_shown_at, last_shown_at, views, shown, lendings) "
            + "values (:id, :experiment, :run, :reader, :variant, :now, :now, 0, '', 0) on conflict do nothing")
    int enter(@Param("id") String id, @Param("experiment") String experiment, @Param("run") int run,
            @Param("reader") String reader, @Param("variant") String variant, @Param("now") Instant now);

    @Modifying
    @Query("update ExperimentExposure e set e.views = e.views + 1, e.lastShownAt = :now, e.shown = :shown "
            + "where e.id = :id")
    int view(@Param("id") String id, @Param("shown") String shown, @Param("now") Instant now);

    @Modifying
    @Query("update ExperimentExposure e set e.lendings = e.lendings + 1 where e.id = :id")
    int lending(@Param("id") String id);

    /** Only the first conversion of each reader, of an item in the last answer, shown since then. */
    @Modifying
    @Query("update ExperimentExposure e set e.convertedAt = :now, e.convertedItem = :item where e.id = :id "
            + "and e.convertedAt is null and e.lastShownAt >= :since and e.shown like concat('%,', :item, ',%')")
    int convert(@Param("id") String id, @Param("item") String item, @Param("since") Instant since,
            @Param("now") Instant now);

    @Query("select e.variant as variant, count(e) as readers, sum(e.views) as views, "
            + "count(e.convertedAt) as conversions, sum(case when e.lendings > 0 then 1 else 0 end) as borrowers, "
            + "sum(e.lendings) as lendings from ExperimentExposure e "
            + "where e.experiment = :experiment and e.run = :run group by e.variant")
    List<Totals> totals(@Param("experiment") String experiment, @Param("run") int run);

    interface Totals {
        Variant getVariant();

        long getReaders();

        long getViews();

        long getConversions();

        long getBorrowers();

        long getLendings();
    }
}
