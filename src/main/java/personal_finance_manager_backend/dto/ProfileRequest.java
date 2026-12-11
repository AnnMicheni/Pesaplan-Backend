package personal_finance_manager_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body for PUT /api/users/me (the Profile page). */
public record ProfileRequest(

        @NotBlank(message = "Enter your first name.")
        @Size(max = 40, message = "Keep your first name under 40 characters.")
        String firstName,

        @NotBlank(message = "Enter your last name.")
        @Size(max = 40, message = "Keep your last name under 40 characters.")
        String lastName,

        @NotBlank(message = "Enter a valid email address.")
        @Email(message = "Enter a valid email address.")
        String email,

        // Optional. Digits, spaces and a leading +, e.g. "+254 712 345 678"
        @Pattern(regexp = "^$|^\\+?[0-9 ]{7,19}$", message = "Enter a valid phone number, e.g. +254 712 345 678.")
        String phone,

        @Size(max = 60, message = "Keep the country under 60 characters.")
        String country,

        @Pattern(regexp = "^$|KES|UGX|TZS|USD|EUR|GBP", message = "Choose a currency from the list.")
        String currency
) {
}
