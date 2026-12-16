package com.example.mediacms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record CommentRequest(
        @NotBlank(message = "Author must not be blank")
        @Size(max = 255, message = "Author must be at most 255 characters")
        String author,

        @NotBlank(message = "Text must not be blank")
        @Size(max = 2000, message = "Text must be at most 2000 characters")
        String text,

        @Size(max = 10, message = "At most 10 metadata entries are allowed")
        Map<String, Object> metadata) {
}
