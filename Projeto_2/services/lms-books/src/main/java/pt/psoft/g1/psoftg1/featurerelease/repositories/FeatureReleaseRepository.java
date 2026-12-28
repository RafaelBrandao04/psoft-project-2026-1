package pt.psoft.g1.psoftg1.featurerelease.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

import pt.psoft.g1.psoftg1.featurerelease.model.FeatureRelease;

public interface FeatureReleaseRepository extends CrudRepository<FeatureRelease, String> {

    Optional<FeatureRelease> findByFeature(String feature);

    List<FeatureRelease> findAllByOrderByFeature();
}
