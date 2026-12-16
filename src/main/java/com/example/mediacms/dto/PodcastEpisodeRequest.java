package com.example.mediacms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record PodcastEpisodeRequest(
        @NotNull(message = "Episode number must not be null")
        @Positive(message = "Episode number must be positive")
        Integer episodeNumber,

        @NotBlank(message = "Title must not be blank")
        @Size(max = 255, message = "Title must be at most 255 characters")
        String title,

        @NotBlank(message = "Audio URL must not be blank")
        @Size(max = 1024, message = "Audio URL must be at most 1024 characters")
        @URL(message = "Audio URL must be a valid URL")
        String audioUrl,

        @NotNull(message = "Duration must not be null")
        @Positive(message = "Duration must be a positive number of seconds")
        Long durationSeconds) {
}
