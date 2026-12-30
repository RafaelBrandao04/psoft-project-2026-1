package pt.psoft.g1.psoftg1.lendingmanagement.recommendations;

import pt.psoft.g1.psoftg1.experiments.model.Variant;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The two variants of the experiment. They only differ in the order: the same books can be recommended, and the list
 * has the same size, so a difference in the result comes from the order and not from anything else.
 * <ul>
 *   <li>A: the most borrowed books first.</li>
 *   <li>B: first the genres the reader borrowed the most, and in each one the most borrowed books; then the others, as
 *       in A.</li>
 * </ul>
 */
public final class RecommendationRanking {

    /** @param lendings how many times the book was lent, to anyone */
    public record Candidate(String isbn, String title, String genre, long lendings) {
    }

    private RecommendationRanking() {
    }

    /** @param borrowedGenres the genre of each lending of the reader, repeated and possibly null */
    public static List<Candidate> rank(Variant variant, List<Candidate> candidates, List<String> borrowedGenres,
            int size) {
        Comparator<Candidate> mostBorrowed = Comparator.comparingLong(Candidate::lendings).reversed()
                .thenComparing(Candidate::isbn);
        Comparator<Candidate> order = mostBorrowed;
        if (variant == Variant.B) {
            Map<String, Long> affinity = borrowedGenres.stream().filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            order = Comparator.<Candidate>comparingLong(c -> affinityOf(c, affinity)).reversed()
                    .thenComparing(mostBorrowed);
        }
        return candidates.stream().sorted(order).limit(size).toList();
    }

    private static long affinityOf(Candidate candidate, Map<String, Long> affinity) {
        return candidate.genre() == null ? 0 : affinity.getOrDefault(candidate.genre(), 0L);
    }
}
