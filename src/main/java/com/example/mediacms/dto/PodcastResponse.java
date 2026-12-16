package com.example.mediacms.dto;

import com.example.mediacms.entity.Podcast;
import com.example.mediacms.entity.PodcastEpisode;

import java.util.List;

public record PodcastResponse(
        Long id,
        String title,
        List<PodcastEpisodeResponse> episodes) {

    public static PodcastResponse from(Podcast podcast) {
        List<PodcastEpisodeResponse> episodes = podcast.getEpisodes().stream()
                .map(PodcastEpisodeResponse::from)
                .toList();
        return new PodcastResponse(podcast.getId(), podcast.getTitle(), episodes);
    }

    public static PodcastEpisodeResponse episodeFrom(PodcastEpisode episode) {
        return PodcastEpisodeResponse.from(episode);
    }
}
