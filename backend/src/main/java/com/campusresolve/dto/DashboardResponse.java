package com.campusresolve.dto;

public record DashboardResponse(
    long total, long pending, long inProgress, long resolved, double resolutionRatePercent
) { }
