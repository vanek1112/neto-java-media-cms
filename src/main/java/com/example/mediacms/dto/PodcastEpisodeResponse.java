package com.example.mediacms.dto;

import com.example.mediacms.entity.PodcastEpisode;

public record PodcastEpisodeResponse(
        Long id,
        Integer episodeNumber,
        String title,
        String audioUrl,
        Long durationSeconds) {

    public static PodcastEpisodeResponse from(PodcastEpisode episode) {
        return new PodcastEpisodeResponse(episode.getId(), episode.getEpisodeNumber(), episode.getTitle(),
                episode.getAudioUrl(), episode.getDurationSeconds());
    }
}
