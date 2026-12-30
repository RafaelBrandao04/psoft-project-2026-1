package pt.psoft.g1.psoftg1.experiments.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.psoft.g1.psoftg1.experiments.model.ExperimentRun;

import java.util.List;
import java.util.Optional;

public interface ExperimentRunRepository extends JpaRepository<ExperimentRun, String> {

    Optional<ExperimentRun> findFirstByExperimentOrderByRunDesc(String experiment);

    List<ExperimentRun> findByExperimentOrderByRunDesc(String experiment);
}
