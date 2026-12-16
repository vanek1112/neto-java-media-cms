package com.example.mediacms.content;

import com.example.mediacms.exception.BadRequestException;

import java.util.Locale;

public enum ContentType {
    ARTICLE,
    VIDEO,
    PODCAST;

    public static ContentType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("Content type must not be blank");
        }
        try {
            return ContentType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(
                    "Unknown content type: '" + raw + "'. Supported values: article, video, podcast");
        }
    }
}
