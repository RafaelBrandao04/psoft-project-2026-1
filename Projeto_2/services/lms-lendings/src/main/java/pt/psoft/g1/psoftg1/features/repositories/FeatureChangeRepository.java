package pt.psoft.g1.psoftg1.features.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.psoft.g1.psoftg1.features.model.FeatureChange;

import java.util.List;

public interface FeatureChangeRepository extends JpaRepository<FeatureChange, String> {

    List<FeatureChange> findByFeatureOrderByRevisionAsc(String feature);
}
