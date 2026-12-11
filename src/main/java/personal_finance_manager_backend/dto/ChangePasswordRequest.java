package personal_finance_manager_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for PUT /api/users/me/password (Settings, Security tab). */
public record ChangePasswordRequest(

        @NotBlank(message = "Enter your current password.")
        String currentPassword,

        // BCrypt only reads the first 72 bytes, so longer passwords are refused
        @NotBlank(message = "Use at least 8 characters.")
        @Size(min = 8, max = 72, message = "Use between 8 and 72 characters.")
        String newPassword
) {
}
