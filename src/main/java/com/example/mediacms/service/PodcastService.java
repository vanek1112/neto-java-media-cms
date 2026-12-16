package com.example.mediacms.service;

import com.example.mediacms.dto.PodcastEpisodeRequest;
import com.example.mediacms.dto.PodcastEpisodeResponse;
import com.example.mediacms.dto.PodcastRequest;
import com.example.mediacms.dto.PodcastResponse;
import com.example.mediacms.entity.Podcast;
import com.example.mediacms.entity.PodcastEpisode;
import com.example.mediacms.exception.ConflictException;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.PodcastEpisodeRepository;
import com.example.mediacms.repository.PodcastRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PodcastService {

    private final PodcastRepository podcastRepository;
    private final PodcastEpisodeRepository episodeRepository;

    public PodcastService(PodcastRepository podcastRepository, PodcastEpisodeRepository episodeRepository) {
        this.podcastRepository = podcastRepository;
        this.episodeRepository = episodeRepository;
    }

    @Transactional(readOnly = true)
    public List<PodcastResponse> findAll() {
        return podcastRepository.findAll().stream()
                .map(PodcastResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PodcastResponse findById(Long id) {
        return PodcastResponse.from(getEntity(id));
    }

    @Transactional
    public PodcastResponse create(PodcastRequest request) {
        Podcast podcast = new Podcast();
        podcast.setTitle(request.title());
        return PodcastResponse.from(podcastRepository.save(podcast));
    }

    @CacheEvict(cacheNames = "content", key = "'PODCAST:' + #id")
    @Transactional
    public PodcastResponse update(Long id, PodcastRequest request) {
        Podcast podcast = getEntity(id);
        podcast.setTitle(request.title());
        return PodcastResponse.from(podcastRepository.save(podcast));
    }

    @CacheEvict(cacheNames = "content", key = "'PODCAST:' + #id")
    @Transactional
    public void delete(Long id) {
        if (!podcastRepository.existsById(id)) {
            throw new NotFoundException("Podcast with id %d not found".formatted(id));
        }
        podcastRepository.deleteById(id);
    }

    @CacheEvict(cacheNames = "content", key = "'PODCAST:' + #podcastId")
    @Transactional
    public PodcastEpisodeResponse addEpisode(Long podcastId, PodcastEpisodeRequest request) {
        Podcast podcast = getEntity(podcastId);
        episodeRepository.findByPodcastIdAndEpisodeNumber(podcastId, request.episodeNumber())
                .ifPresent(existing -> {
                    throw new ConflictException("Episode number %d already exists in podcast %d"
                            .formatted(request.episodeNumber(), podcastId));
                });
        PodcastEpisode episode = new PodcastEpisode();
        episode.setPodcast(podcast);
        apply(episode, request);
        PodcastEpisode saved = episodeRepository.save(episode);
        podcast.getEpisodes().add(saved);
        return PodcastEpisodeResponse.from(saved);
    }

    @CacheEvict(cacheNames = "content", key = "'PODCAST:' + #podcastId")
    @Transactional
    public PodcastEpisodeResponse updateEpisode(Long podcastId, Long episodeId, PodcastEpisodeRequest request) {
        PodcastEpisode episode = getEpisodeEntity(podcastId, episodeId);
        apply(episode, request);
        return PodcastEpisodeResponse.from(episodeRepository.save(episode));
    }

    @CacheEvict(cacheNames = "content", key = "'PODCAST:' + #podcastId")
    @Transactional
    public void deleteEpisode(Long podcastId, Long episodeId) {
        PodcastEpisode episode = getEpisodeEntity(podcastId, episodeId);
        episode.getPodcast().getEpisodes().remove(episode);
        episode.setPodcast(null);
        episodeRepository.delete(episode);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return podcastRepository.existsById(id);
    }

    private Podcast getEntity(Long id) {
        return podcastRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Podcast with id %d not found".formatted(id)));
    }

    private PodcastEpisode getEpisodeEntity(Long podcastId, Long episodeId) {
        return episodeRepository.findById(episodeId)
                .filter(episode -> podcastId.equals(episode.getPodcast().getId()))
                .orElseThrow(() -> new NotFoundException(
                        "Episode with id %d not found in podcast %d".formatted(episodeId, podcastId)));
    }

    private void apply(PodcastEpisode episode, PodcastEpisodeRequest request) {
        episode.setEpisodeNumber(request.episodeNumber());
        episode.setTitle(request.title());
        episode.setAudioUrl(request.audioUrl());
        episode.setDurationSeconds(request.durationSeconds());
    }
}
