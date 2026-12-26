package pt.psoft.g1.psoftg1.bootstrapping;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.readermanagement.repositories.ReaderRepository;
import pt.psoft.g1.psoftg1.readermanagement.services.CreateReaderRequest;
import pt.psoft.g1.psoftg1.readermanagement.services.ReaderService;

import java.util.List;

/** Seeds the profiles of the readers whose accounts are seeded by the bootstrap profile of lms-authnusers. */
@Component
@Profile("bootstrap")
@RequiredArgsConstructor
public class ReaderBootstrapper implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ReaderBootstrapper.class);

    private final ReaderRepository readerRepository;
    private final ReaderService readerService;

    @Override
    public void run(String... args) {
        createIfAbsent("manuel@gmail.com", "Manuel Sarapinto das Coives", "2000-01-01", "919191919",
                List.of("Fantasia", "Infantil"));
        createIfAbsent("joao@gmail.com", "João Ratao", "1995-06-02", "929292929",
                List.of("Romance", "Sci-Fi"));
        createIfAbsent("pedro@gmail.com", "Pedro Das Cenas", "2001-12-03", "932323232",
                List.of("Ficção Científica", "Informação"));
    }

    private void createIfAbsent(String email, String fullName, String birthDate, String phone, List<String> interests) {
        if (readerRepository.findByUsername(email).isPresent()) {
            return;
        }
        CreateReaderRequest req = new CreateReaderRequest();
        req.setUsername(email);
        req.setFullName(fullName);
        req.setBirthDate(birthDate);
        req.setPhoneNumber(phone);
        req.setGdpr(true);
        req.setMarketing(true);
        req.setThirdParty(false);
        req.setInterestList(interests);
        try {
            readerService.createForExistingAccount(req, null);
            log.info("[BOOTSTRAP] Seeded reader '{}'", email);
        } catch (ConflictException | DataIntegrityViolationException ex) {
            log.info("[BOOTSTRAP] Reader '{}' was seeded by another replica", email);
        }
    }
}
