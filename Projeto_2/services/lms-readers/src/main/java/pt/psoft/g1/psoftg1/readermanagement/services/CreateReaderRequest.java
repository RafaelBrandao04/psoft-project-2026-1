package pt.psoft.g1.psoftg1.readermanagement.services;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
@NoArgsConstructor
public class CreateReaderRequest {

    @NotBlank
    @Email
    private String username;

    @NotBlank
    @ToString.Exclude
    private String password;

    @NotBlank
    private String fullName;

    @NotBlank
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String birthDate;

    @NotBlank
    private String phoneNumber;

    @Nullable
    private MultipartFile photo;

    private boolean gdpr;
    private boolean marketing;
    private boolean thirdParty;

    @Nullable
    private List<String> interestList;

    public boolean getThirdParty() {
        return thirdParty;
    }

    public boolean getMarketing() {
        return marketing;
    }

    public boolean getGdpr() {
        return gdpr;
    }
}
