package com.campusresolve.dto;
import jakarta.validation.constraints.NotNull;

import jakarta.validation.constraints.Positive;
public record AssignStaffRequest(@NotNull @Positive Long staffId) { }
