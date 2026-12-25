package pt.psoft.g1.psoftg1.readermanagement.services;

import jakarta.annotation.Nullable;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
@NoArgsConstructor
public class UpdateReaderRequest {
    private String number;

    @Nullable
    private String username;

    @Nullable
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
