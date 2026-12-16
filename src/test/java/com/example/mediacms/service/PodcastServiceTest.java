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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PodcastServiceTest {

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private PodcastEpisodeRepository episodeRepository;

    private PodcastService podcastService;

    @BeforeEach
    void setUp() {
        podcastService = new PodcastService(podcastRepository, episodeRepository);
    }

    private static Podcast podcast(Long id, String title) {
        Podcast podcast = new Podcast();
        podcast.setId(id);
        podcast.setTitle(title);
        return podcast;
    }

    private static PodcastEpisode episode(Long id, Podcast podcast, int number, String title) {
        PodcastEpisode episode = new PodcastEpisode();
        episode.setId(id);
        episode.setPodcast(podcast);
        episode.setEpisodeNumber(number);
        episode.setTitle(title);
        episode.setAudioUrl("https://cdn.example.com/ep" + number + ".mp3");
        episode.setDurationSeconds(600L);
        return episode;
    }

    private static PodcastEpisodeRequest episodeRequest(int number) {
        return new PodcastEpisodeRequest(number, "Episode " + number,
                "https://cdn.example.com/ep" + number + ".mp3", 600L);
    }

    @Test
    void createSavesAndReturnsMappedPodcast() {
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> {
            Podcast toSave = invocation.getArgument(0);
            toSave.setId(1L);
            return toSave;
        });

        PodcastResponse response = podcastService.create(new PodcastRequest("DevTalk"));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.title()).isEqualTo("DevTalk");
        assertThat(response.episodes()).isEmpty();
    }

    @Test
    void addEpisodeSavesEpisodeLinkedToPodcast() {
        Podcast podcast = podcast(1L, "DevTalk");
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(episodeRepository.findByPodcastIdAndEpisodeNumber(1L, 3)).thenReturn(Optional.empty());
        when(episodeRepository.save(any(PodcastEpisode.class))).thenAnswer(invocation -> {
            PodcastEpisode toSave = invocation.getArgument(0);
            toSave.setId(10L);
            return toSave;
        });

        PodcastEpisodeResponse response = podcastService.addEpisode(1L, episodeRequest(3));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.episodeNumber()).isEqualTo(3);
        assertThat(podcast.getEpisodes()).hasSize(1);
    }

    @Test
    void addEpisodeThrowsConflictWhenEpisodeNumberAlreadyExists() {
        Podcast podcast = podcast(1L, "DevTalk");
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(episodeRepository.findByPodcastIdAndEpisodeNumber(1L, 1))
                .thenReturn(Optional.of(episode(9L, podcast, 1, "Duplicate")));

        assertThatThrownBy(() -> podcastService.addEpisode(1L, episodeRequest(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");

        verify(episodeRepository, never()).save(any(PodcastEpisode.class));
    }

    @Test
    void addEpisodeThrowsNotFoundWhenPodcastMissing() {
        when(podcastRepository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.addEpisode(77L, episodeRequest(1)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateEpisodeAppliesChanges() {
        Podcast podcast = podcast(1L, "DevTalk");
        PodcastEpisode existing = episode(5L, podcast, 1, "Old title");
        when(episodeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(episodeRepository.save(any(PodcastEpisode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PodcastEpisodeResponse updated = podcastService.updateEpisode(1L, 5L,
                new PodcastEpisodeRequest(1, "New title", "https://cdn.example.com/new.mp3", 900L));

        assertThat(updated.title()).isEqualTo("New title");
        assertThat(updated.durationSeconds()).isEqualTo(900L);
    }

    @Test
    void updateEpisodeThrowsNotFoundWhenEpisodeBelongsToAnotherPodcast() {
        Podcast anotherPodcast = podcast(2L, "Other");
        PodcastEpisode existing = episode(5L, anotherPodcast, 1, "Foreign");
        when(episodeRepository.findById(5L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> podcastService.updateEpisode(1L, 5L, episodeRequest(1)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteEpisodeRemovesEpisodeFromPodcast() {
        Podcast podcast = podcast(1L, "DevTalk");
        PodcastEpisode existing = episode(5L, podcast, 1, "To delete");
        podcast.getEpisodes().add(existing);
        when(episodeRepository.findById(5L)).thenReturn(Optional.of(existing));

        podcastService.deleteEpisode(1L, 5L);

        verify(episodeRepository).delete(existing);
        assertThat(podcast.getEpisodes()).isEmpty();
    }

    @Test
    void deleteRemovesExistingPodcast() {
        when(podcastRepository.existsById(1L)).thenReturn(true);

        podcastService.delete(1L);

        verify(podcastRepository).deleteById(1L);
    }

    @Test
    void deleteThrowsNotFoundWhenPodcastMissing() {
        when(podcastRepository.existsById(2L)).thenReturn(false);

        assertThatThrownBy(() -> podcastService.delete(2L))
                .isInstanceOf(NotFoundException.class);
    }
}
