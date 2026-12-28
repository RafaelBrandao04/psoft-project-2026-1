package pt.psoft.g1.psoftg1.featureflags.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.psoft.g1.psoftg1.featureflags.model.FeatureFlag;

public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, String> {

    /**
     * Creates the flag unless it already exists; returns 1 when created and 0 otherwise. Replicas that start at the
     * same time all seed it, and a duplicate-key exception would doom the transaction and stop the startup.
     */
    @Modifying
    @Query(nativeQuery = true, value = "INSERT INTO t_feature_flag (flag_key, version, enabled, rollout_percentage, "
            + "description, updated_at, updated_by, last_change_reason) "
            + "VALUES (:#{#flag.flagKey}, 0, :#{#flag.enabled}, :#{#flag.rolloutPercentage}, :#{#flag.description}, "
            + ":#{#flag.updatedAt}, :#{#flag.updatedBy}, :#{#flag.lastChangeReason}) ON CONFLICT DO NOTHING")
    int insertIfAbsent(@Param("flag") FeatureFlag flag);
}
