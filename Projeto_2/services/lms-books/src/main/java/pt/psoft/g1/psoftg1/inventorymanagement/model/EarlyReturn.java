package pt.psoft.g1.psoftg1.inventorymanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

/**
 * The return of a lending in which the copy is not lent here: the event that starts that lending is still to come.
 * It is kept so that the late start is not applied, which would leave the copy lent for ever. Two replicas of the
 * relay can publish the two events of a short lending in the wrong order.
 */
@Entity
@Table(name = "book_copy_early_returns")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EarlyReturn {

    @Id
    @Column(name = "lending_number", nullable = false, updatable = false, length = 32)
    private String lendingNumber;

    @Column(name = "copy_id", nullable = false, updatable = false, length = 40)
    private String copyId;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    public EarlyReturn(String lendingNumber, String copyId, Instant receivedAt) {
        this.lendingNumber = Objects.requireNonNull(lendingNumber, "lendingNumber");
        this.copyId = Objects.requireNonNull(copyId, "copyId");
        this.receivedAt = Objects.requireNonNull(receivedAt, "receivedAt");
    }
}
