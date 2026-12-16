package com.example.mediacms.dto;

public record PopularEntry(
        int rank,
        String contentType,
        Long contentId,
        long views) {
}
