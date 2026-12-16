package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.ContentDto;
import com.example.mediacms.entity.Article;
import com.example.mediacms.entity.Podcast;
import com.example.mediacms.entity.PodcastEpisode;
import com.example.mediacms.entity.Video;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.ArticleRepository;
import com.example.mediacms.repository.PodcastRepository;
import com.example.mediacms.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private PodcastRepository podcastRepository;

    private ContentService contentService;

    @BeforeEach
    void setUp() {
        contentService = new ContentService(articleRepository, videoRepository, podcastRepository);
    }

    @Test
    void getContentMapsArticle() {
        Article article = new Article();
        article.setId(1L);
        article.setTitle("Title");
        article.setContent("Body");
        article.setAuthor("Author");
        article.setPublishedAt(OffsetDateTime.parse("2026-01-15T10:00:00Z"));
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        ContentDto dto = contentService.getContent(ContentType.ARTICLE, 1L);

        assertThat(dto.getContentType()).isEqualTo("ARTICLE");
        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getAuthor()).isEqualTo("Author");
        assertThat(dto.getText()).isEqualTo("Body");
        assertThat(dto.getUrl()).isNull();
    }

    @Test
    void getContentMapsVideo() {
        Video video = new Video();
        video.setId(2L);
        video.setTitle("Clip");
        video.setUrl("https://cdn.example.com/clip.mp4");
        video.setDurationSeconds(150L);
        when(videoRepository.findById(2L)).thenReturn(Optional.of(video));

        ContentDto dto = contentService.getContent(ContentType.VIDEO, 2L);

        assertThat(dto.getContentType()).isEqualTo("VIDEO");
        assertThat(dto.getUrl()).isEqualTo("https://cdn.example.com/clip.mp4");
        assertThat(dto.getDurationSeconds()).isEqualTo(150L);
        assertThat(dto.getAuthor()).isNull();
    }

    @Test
    void getContentMapsPodcastWithEpisodes() {
        Podcast podcast = new Podcast();
        podcast.setId(3L);
        podcast.setTitle("DevTalk");
        PodcastEpisode first = new PodcastEpisode();
        first.setId(10L);
        first.setEpisodeNumber(1);
        first.setTitle("Ep1");
        first.setAudioUrl("https://cdn.example.com/ep1.mp3");
        first.setDurationSeconds(600L);
        podcast.getEpisodes().add(first);
        when(podcastRepository.findById(3L)).thenReturn(Optional.of(podcast));

        ContentDto dto = contentService.getContent(ContentType.PODCAST, 3L);

        assertThat(dto.getContentType()).isEqualTo("PODCAST");
        assertThat(dto.getEpisodes()).hasSize(1);
        assertThat(dto.getEpisodes().get(0).getTitle()).isEqualTo("Ep1");
        assertThat(dto.getEpisodes().get(0).getAudioUrl()).isEqualTo("https://cdn.example.com/ep1.mp3");
    }

    @Test
    void getContentThrowsNotFoundWhenMissing() {
        when(articleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contentService.getContent(ContentType.ARTICLE, 404L))
                .isInstanceOf(NotFoundException.class);
    }
}
