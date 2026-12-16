package com.example.mediacms.dto;

public record ViewResponse(
        String contentType,
        Long contentId,
        long totalViews,
        long hourViews) {
}
