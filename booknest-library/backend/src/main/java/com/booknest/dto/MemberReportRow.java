package com.booknest.dto;

public record MemberReportRow(Long memberId, String fullName, int returnedCount, int lateCount, long totalFine) {}
