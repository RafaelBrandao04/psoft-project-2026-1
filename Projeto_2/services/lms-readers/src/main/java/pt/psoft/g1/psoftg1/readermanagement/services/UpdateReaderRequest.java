package pt.psoft.g1.psoftg1.readermanagement.services;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
@NoArgsConstructor
public class UpdateReaderRequest {
    private String number;

    @Nullable
    @Email
    private String username;

    @Nullable
    @ToString.Exclude
    private String password;

    @Nullable
    private String fullName;

    @Nullable
    private String birthDate;

    @Nullable
    private String phoneNumber;

    @Nullable
    private Boolean marketing;

    @Nullable
    private Boolean thirdParty;

    @Nullable
    private List<String> interestList;

    @Nullable
    private MultipartFile photo;
}
