package pt.psoft.g1.psoftg1.features.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.psoft.g1.psoftg1.features.model.FeatureSwitch;

public interface FeatureSwitchRepository extends JpaRepository<FeatureSwitch, String> {
}
