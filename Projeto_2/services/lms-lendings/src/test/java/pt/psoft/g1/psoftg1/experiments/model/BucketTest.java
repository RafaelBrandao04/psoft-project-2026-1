package pt.psoft.g1.psoftg1.experiments.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class BucketTest {

    private static final String EXPERIMENT = "lending-recommendations";
    private static final int READERS = 20_000;

    /** Values computed outside Java: another replica, or another version, must place the reader in the same group. */
    @Test
    void theSameReaderAlwaysFallsInTheSamePlace() {
        assertThat(Bucket.of(EXPERIMENT, 1, "2026/4")).isEqualTo(new Bucket(25, Variant.A));
        assertThat(Bucket.of(EXPERIMENT, 1, "2026/9")).isEqualTo(new Bucket(43, Variant.B));
        assertThat(Bucket.of(EXPERIMENT, 2, "2026/5")).isEqualTo(new Bucket(85, Variant.B));
    }

    @Test
    void theReadersAreSpreadEvenlyAndTheVariantDoesNotDependOnTheSample() {
        List<Bucket> all = buckets(1);
        assertThat(all).allMatch(b -> b.sample() >= 0 && b.sample() < 100);
        assertThat(shareOfB(all)).isCloseTo(0.5, within(0.02));
        List<Bucket> tenPercent = all.stream().filter(b -> b.sample() < 10).toList();
        assertThat((double) tenPercent.size() / READERS).isCloseTo(0.1, within(0.01));
        assertThat(shareOfB(tenPercent)).isCloseTo(0.5, within(0.05));
    }

    @Test
    void eachRunMixesTheReadersAgain() {
        List<Bucket> first = buckets(1);
        List<Bucket> second = buckets(2);
        long same = IntStream.range(0, READERS).filter(i -> first.get(i).variant() == second.get(i).variant()).count();
        assertThat((double) same / READERS).isCloseTo(0.5, within(0.02));
    }

    private static List<Bucket> buckets(int run) {
        return IntStream.range(0, READERS).mapToObj(i -> Bucket.of(EXPERIMENT, run, "2026/" + i)).toList();
    }

    private static double shareOfB(List<Bucket> buckets) {
        return (double) buckets.stream().filter(b -> b.variant() == Variant.B).count() / buckets.size();
    }
}
