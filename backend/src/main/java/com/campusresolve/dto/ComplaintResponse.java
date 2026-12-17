package com.campusresolve.dto;
import java.time.LocalDateTime;

public record ComplaintResponse(
    Long id, String ticketCode, String category, String location, String description,
    String status, String studentName, String assignedStaff,
    LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime resolvedAt
) { }
