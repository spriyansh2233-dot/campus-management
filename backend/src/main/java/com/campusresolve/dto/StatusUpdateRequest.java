package com.campusresolve.dto;
import com.campusresolve.entity.ComplaintStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull ComplaintStatus status) { }
