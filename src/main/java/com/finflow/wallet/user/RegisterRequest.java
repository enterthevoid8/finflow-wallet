package com.finflow.wallet.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Registration payload. */
public record RegisterRequest(

        @NotBlank @Email
        String email,

        @NotBlank
        @Pattern(regexp = "\\+?[0-9]{10,15}", message = "must be a valid phone number")
        String phone,

        @NotBlank
        @Size(min = 8, max = 72, message = "password must be 8-72 characters")
        String password,

        @NotBlank
        @Size(max = 150)
        String fullName
) {
}
