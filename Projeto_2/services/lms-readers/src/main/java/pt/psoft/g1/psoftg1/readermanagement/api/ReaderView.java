package pt.psoft.g1.psoftg1.readermanagement.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * REST response DTO preserving 100% backward compatibility with P1 ReaderView (ASR-COMPAT),
 * plus additive optional fields (membershipStatus, blockedForLending) following Expand-and-Contract.
 */
@Data
@Schema(description = "A Reader")
public class ReaderView {
    private String readerNumber;
    private String email;
    private String fullName;
    private String birthDate;
    private String phoneNumber;
    private String photo;
    private boolean gdprConsent;
    private boolean marketingConsent;
    private boolean thirdPartySharingConsent;
    private List<String> interestList;
    private String membershipStatus;
    private boolean blockedForLending;
}
