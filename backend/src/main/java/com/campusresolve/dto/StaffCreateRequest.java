package com.campusresolve.dto;
import jakarta.validation.constraints.*;

public record StaffCreateRequest(
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Size(max = 80) String department,
    @Email @Size(max = 160) String email
) { }
