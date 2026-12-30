package pt.psoft.g1.psoftg1.lendingmanagement.recommendations;

import org.junit.jupiter.api.Test;
import pt.psoft.g1.psoftg1.experiments.model.Variant;
import pt.psoft.g1.psoftg1.lendingmanagement.recommendations.RecommendationRanking.Candidate;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationRankingTest {

    private static final List<Candidate> BOOKS = List.of(
            new Candidate("5", "Sem género", null, 1),
            new Candidate("4", "Fantasia menos lida", "Fantasia", 2),
            new Candidate("3", "Fantasia mais lida", "Fantasia", 5),
            new Candidate("2", "Infantil", "Infantil", 9),
            new Candidate("1", "Thriller", "Thriller", 9));

    @Test
    void aOrdersByLendingsAndIgnoresTheReader() {
        assertThat(isbns(Variant.A, List.of("Fantasia"), 5)).containsExactly("1", "2", "3", "4", "5");
    }

    @Test
    void bPutsTheGenresOfTheReaderFirstAndThenTheOthersAsInA() {
        assertThat(isbns(Variant.B, List.of("Fantasia"), 5)).containsExactly("3", "4", "1", "2", "5");
    }

    @Test
    void bPrefersTheGenreTheReaderBorrowedTheMost() {
        assertThat(isbns(Variant.B, Arrays.asList("Infantil", "Fantasia", null, "Fantasia"), 4))
                .containsExactly("3", "4", "2", "1");
    }

    @Test
    void withoutKnownGenresBIsEqualToA() {
        assertThat(isbns(Variant.B, List.of(), 5)).isEqualTo(isbns(Variant.A, List.of(), 5));
        assertThat(isbns(Variant.B, List.of("Poesia"), 5)).isEqualTo(isbns(Variant.A, List.of(), 5));
    }

    @Test
    void bothReturnAListOfTheSameSize() {
        assertThat(isbns(Variant.A, List.of("Fantasia"), 3)).hasSize(3);
        assertThat(isbns(Variant.B, List.of("Fantasia"), 3)).hasSize(3);
    }

    private static List<String> isbns(Variant variant, List<String> borrowedGenres, int size) {
        return RecommendationRanking.rank(variant, BOOKS, borrowedGenres, size).stream().map(Candidate::isbn).toList();
    }
}
