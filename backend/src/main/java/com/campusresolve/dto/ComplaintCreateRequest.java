package com.campusresolve.dto;
import jakarta.validation.constraints.*;

public record ComplaintCreateRequest(
    @NotNull Long categoryId,
    @NotBlank @Size(max = 160) String location,
    @NotBlank @Size(max = 1000) String description
) { }
