package com.example.mediacms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record ArticleRequest(
        @NotBlank(message = "Title must not be blank")
        @Size(max = 255, message = "Title must be at most 255 characters")
        String title,

        @NotBlank(message = "Content must not be blank")
        String content,

        @NotBlank(message = "Author must not be blank")
        @Size(max = 255, message = "Author must be at most 255 characters")
        String author,

        OffsetDateTime publishedAt) {
}
