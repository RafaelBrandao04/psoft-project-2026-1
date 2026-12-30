package pt.psoft.g1.psoftg1.experiments.model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Where a reader falls in a run: a hash of the run and the reader, so every replica gives the same answer without
 * talking to the others. Who takes part and which variant they get come from different bytes of the hash: one says
 * nothing about the other. The run is part of the key, so that each run mixes the readers again.
 *
 * @param sample 0 to 99: the reader takes part when it is below the participation
 */
public record Bucket(int sample, Variant variant) {

    public static Bucket of(String experiment, int run, String readerNumber) {
        ByteBuffer hash = ByteBuffer.wrap(sha256(experiment + "#" + run + ":" + readerNumber));
        int sample = Integer.remainderUnsigned(hash.getInt(), 100);
        return new Bucket(sample, Integer.remainderUnsigned(hash.getInt(), 2) == 0 ? Variant.A : Variant.B);
    }

    private static byte[] sha256(String key) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
