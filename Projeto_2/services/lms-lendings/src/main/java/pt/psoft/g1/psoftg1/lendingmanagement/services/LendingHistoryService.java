package pt.psoft.g1.psoftg1.lendingmanagement.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.lendingmanagement.repositories.LendingRepository;

import java.util.List;

/**
 * Publishes every lending again, in pages, so the query side of lms-books can build its statistics from the lendings
 * made before it existed (or after losing its database). Each page has its own transaction, so a long history does
 * not hold one open; the pages can repeat without effect, because the lendings are identified by their number.
 */
@Service
public class LendingHistoryService {

    private static final Logger log = LoggerFactory.getLogger(LendingHistoryService.class);

    private final LendingRepository repository;
    private final LendingEventPublisher publisher;
    private final TransactionTemplate transaction;
    private final int pageSize;

    public LendingHistoryService(LendingRepository repository, LendingEventPublisher publisher,
            PlatformTransactionManager transactionManager,
            @Value("${lms.lending-history.page-size:100}") int pageSize) {
        this.repository = repository;
        this.publisher = publisher;
        this.transaction = new TransactionTemplate(transactionManager);
        this.pageSize = pageSize;
    }

    /** Without lendings there is still one (last) page: it tells the consumer that the history is complete. */
    public int publishAll() {
        int page = 0;
        Long after = 0L;
        while (after != null) {
            int number = page++;
            long from = after;
            after = transaction.execute(status -> publishPage(number, from));
        }
        log.info("[LENDINGS] Lending history published in {} page(s)", page);
        return page;
    }

    /** Returns the key where the next page starts, or null after the last one. */
    private Long publishPage(int number, long after) {
        List<Lending> found = repository.findAfter(after, PageRequest.of(0, pageSize + 1));
        boolean last = found.size() <= pageSize;
        List<Lending> lendings = last ? found : found.subList(0, pageSize);
        publisher.lendingHistory(number, last, lendings);
        return last ? null : lendings.get(lendings.size() - 1).getPk();
    }
}
