package pt.psoft.g1.psoftg1.lendingmanagement.api;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Builds the P1 representation. The book and reader links point to the same paths as before; the gateway routes them
 * to lms-books and lms-readers.
 */
@Component
@RequiredArgsConstructor
public class LendingViewMapper {

    private final Clock clock;

    public LendingView toLendingView(Lending lending) {
        LocalDate today = LocalDate.now(clock);
        LendingView view = new LendingView();
        view.setLendingNumber(lending.getLendingNumber());
        view.setBookTitle(lending.getBookTitle());
        view.setStartDate(lending.getStartDate());
        view.setLimitDate(lending.getLimitDate());
        view.setReturnedDate(lending.getReturnedDate());
        view.setLostDate(lending.getLostDate());
        view.setDaysUntilReturn(lending.getDaysUntilReturn(today).orElse(null));
        view.setDaysOverdue(lending.getDaysOverdue(today).orElse(null));
        view.setFineValueInCents(lending.getFineValueInCents(today).orElse(null));

        LendingView.Links links = new LendingView.Links();
        links.setSelf(link("/api/lendings/" + lending.getLendingNumber()));
        links.setBook(link("/api/books/" + lending.getIsbn()));
        links.setReader(link("/api/readers/" + lending.getReaderNumber()));
        view.setLinks(links);
        return view;
    }

    public List<LendingView> toLendingView(List<Lending> lendings) {
        return lendings.stream().map(this::toLendingView).toList();
    }

    private static Map<String, String> link(String path) {
        return Map.of("href", ServletUriComponentsBuilder.fromCurrentContextPath().path(path).toUriString());
    }
}
