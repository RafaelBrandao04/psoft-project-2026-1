package pt.psoft.g1.psoftg1.usermanagement.services;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/** Changes a user makes to the own account. Null or blank fields stay as they are; roles cannot be changed here. */
@Data
@NoArgsConstructor
public class UpdateOwnAccountRequest {

    @Nullable
    @Email
    private String username;

    @Nullable
    @ToString.Exclude
    private String password;

    @Nullable
    private String name;
}
