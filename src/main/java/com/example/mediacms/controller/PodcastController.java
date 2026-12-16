package com.example.mediacms.controller;

import com.example.mediacms.dto.PodcastEpisodeRequest;
import com.example.mediacms.dto.PodcastEpisodeResponse;
import com.example.mediacms.dto.PodcastRequest;
import com.example.mediacms.dto.PodcastResponse;
import com.example.mediacms.service.PodcastService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/podcasts")
@Tag(name = "Podcasts", description = "CRUD подкастов и управление эпизодами")
public class PodcastController {

    private final PodcastService podcastService;

    public PodcastController(PodcastService podcastService) {
        this.podcastService = podcastService;
    }

    @PostMapping
    public ResponseEntity<PodcastResponse> create(@Valid @RequestBody PodcastRequest request) {
        PodcastResponse created = podcastService.create(request);
        return ResponseEntity.created(URI.create("/api/podcasts/" + created.id())).body(created);
    }

    @GetMapping
    public List<PodcastResponse> findAll() {
        return podcastService.findAll();
    }

    @GetMapping("/{id}")
    public PodcastResponse findById(@PathVariable Long id) {
        return podcastService.findById(id);
    }

    @PutMapping("/{id}")
    public PodcastResponse update(@PathVariable Long id, @Valid @RequestBody PodcastRequest request) {
        return podcastService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        podcastService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{podcastId}/episodes")
    public ResponseEntity<PodcastEpisodeResponse> addEpisode(@PathVariable Long podcastId,
                                                             @Valid @RequestBody PodcastEpisodeRequest request) {
        PodcastEpisodeResponse created = podcastService.addEpisode(podcastId, request);
        return ResponseEntity.created(URI.create("/api/podcasts/%d/episodes/%d"
                .formatted(podcastId, created.id()))).body(created);
    }

    @PutMapping("/{podcastId}/episodes/{episodeId}")
    public PodcastEpisodeResponse updateEpisode(@PathVariable Long podcastId, @PathVariable Long episodeId,
                                                @Valid @RequestBody PodcastEpisodeRequest request) {
        return podcastService.updateEpisode(podcastId, episodeId, request);
    }

    @DeleteMapping("/{podcastId}/episodes/{episodeId}")
    public ResponseEntity<Void> deleteEpisode(@PathVariable Long podcastId, @PathVariable Long episodeId) {
        podcastService.deleteEpisode(podcastId, episodeId);
        return ResponseEntity.noContent().build();
    }
}
