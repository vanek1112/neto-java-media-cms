package com.example.mediacms.repository;

import com.example.mediacms.entity.PodcastEpisode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PodcastEpisodeRepository extends JpaRepository<PodcastEpisode, Long> {

    Optional<PodcastEpisode> findByPodcastIdAndEpisodeNumber(Long podcastId, Integer episodeNumber);
}
