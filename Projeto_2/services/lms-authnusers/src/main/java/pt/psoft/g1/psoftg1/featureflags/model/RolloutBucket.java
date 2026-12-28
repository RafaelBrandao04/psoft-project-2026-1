package pt.psoft.g1.psoftg1.featureflags.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Deterministic, cross-language rollout bucketing (0..99) using SHA-256.
 * <p>
 * Algorithm: take the first 4 bytes of {@code SHA-256(flagKey + ":" + subjectKey)} (UTF-8)
 * as a big-endian unsigned 32-bit integer and compute {@code u32 % 100}.
 * This guarantees identical assignment across all service replicas and strict monotonicity
 * across progressive rings ({@code 0% ⊂ 10% ⊂ 25% ⊂ 50% ⊂ 100%}).
 */
public final class RolloutBucket {

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final long BUCKET_COUNT = 100L;

    private RolloutBucket() {
        // utility class
    }

    public static int compute(final String flagKey, final String subjectKey) {
        if (flagKey == null || flagKey.isBlank()) {
            throw new IllegalArgumentException("flagKey must not be null or blank");
        }
        if (subjectKey == null || subjectKey.isBlank()) {
            throw new IllegalArgumentException("subjectKey must not be null or blank");
        }
        final byte[] input = (flagKey + ":" + subjectKey).getBytes(StandardCharsets.UTF_8);
        final byte[] digest = sha256(input);
        final long unsigned32 = ((digest[0] & 0xFFL) << 24)
                | ((digest[1] & 0xFFL) << 16)
                | ((digest[2] & 0xFFL) << 8)
                | (digest[3] & 0xFFL);
        return (int) (unsigned32 % BUCKET_COUNT);
    }

    private static byte[] sha256(final byte[] input) {
        try {
            return MessageDigest.getInstance(HASH_ALGORITHM).digest(input);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 MessageDigest not available", ex);
        }
    }
}
