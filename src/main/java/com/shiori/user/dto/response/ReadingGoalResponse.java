package com.shiori.user.dto.response;

public record ReadingGoalResponse(
        int monthlyGoal,
        long readCount,
        double progress
) {
}