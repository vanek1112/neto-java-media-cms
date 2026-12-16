package com.example.mediacms.dto;

import com.example.mediacms.entity.Video;

public record VideoResponse(
        Long id,
        String title,
        String url,
        Long durationSeconds) {

    public static VideoResponse from(Video video) {
        return new VideoResponse(video.getId(), video.getTitle(), video.getUrl(), video.getDurationSeconds());
    }
}
