package com.undoschool.classbook.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Role is required")
    @Pattern(regexp = "TEACHER|PARENT", message = "Role must be TEACHER or PARENT")
    private String role;

    /**
     * Required for PARENT role. Must be a valid IANA timezone ID (e.g. "America/New_York").
     * Ignored for TEACHER.
     */
    private String timezone;
}
