package com.example.mediacms.service;

import com.example.mediacms.dto.VideoRequest;
import com.example.mediacms.dto.VideoResponse;
import com.example.mediacms.entity.Video;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    private VideoService videoService;

    @BeforeEach
    void setUp() {
        videoService = new VideoService(videoRepository);
    }

    private static Video video(Long id, String title) {
        Video video = new Video();
        video.setId(id);
        video.setTitle(title);
        video.setUrl("https://cdn.example.com/" + title + ".mp4");
        video.setDurationSeconds(120L);
        return video;
    }

    @Test
    void createSavesAndReturnsMappedVideo() {
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> {
            Video toSave = invocation.getArgument(0);
            toSave.setId(1L);
            return toSave;
        });

        VideoResponse response = videoService.create(new VideoRequest("Intro", "https://cdn.example.com/intro.mp4", 90L));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.url()).isEqualTo("https://cdn.example.com/intro.mp4");
        assertThat(response.durationSeconds()).isEqualTo(90L);
    }

    @Test
    void findByIdReturnsMappedVideo() {
        when(videoRepository.findById(2L)).thenReturn(Optional.of(video(2L, "Talk")));

        VideoResponse response = videoService.findById(2L);

        assertThat(response.title()).isEqualTo("Talk");
    }

    @Test
    void findByIdThrowsNotFoundExceptionWhenMissing() {
        when(videoRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.findById(3L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("3");
    }

    @Test
    void updateAppliesChangesToExistingVideo() {
        Video existing = video(4L, "Old");
        when(videoRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VideoResponse updated = videoService.update(4L,
                new VideoRequest("New", "https://cdn.example.com/new.mp4", 300L));

        assertThat(updated.title()).isEqualTo("New");
        assertThat(updated.durationSeconds()).isEqualTo(300L);
    }

    @Test
    void updateThrowsNotFoundExceptionWhenMissing() {
        when(videoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.update(5L,
                new VideoRequest("T", "https://cdn.example.com/t.mp4", 60L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRemovesExistingVideo() {
        when(videoRepository.existsById(6L)).thenReturn(true);

        videoService.delete(6L);

        verify(videoRepository).deleteById(6L);
    }

    @Test
    void deleteThrowsNotFoundExceptionWhenMissing() {
        when(videoRepository.existsById(7L)).thenReturn(false);

        assertThatThrownBy(() -> videoService.delete(7L))
                .isInstanceOf(NotFoundException.class);
    }
}
