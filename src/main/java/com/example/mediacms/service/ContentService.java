package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.ContentDto;
import com.example.mediacms.dto.ContentEpisodeDto;
import com.example.mediacms.entity.Article;
import com.example.mediacms.entity.Podcast;
import com.example.mediacms.entity.PodcastEpisode;
import com.example.mediacms.entity.Video;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.ArticleRepository;
import com.example.mediacms.repository.PodcastRepository;
import com.example.mediacms.repository.VideoRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContentService {

    private final ArticleRepository articleRepository;
    private final VideoRepository videoRepository;
    private final PodcastRepository podcastRepository;

    public ContentService(ArticleRepository articleRepository, VideoRepository videoRepository,
                          PodcastRepository podcastRepository) {
        this.articleRepository = articleRepository;
        this.videoRepository = videoRepository;
        this.podcastRepository = podcastRepository;
    }

    @Cacheable(cacheNames = "content", key = "#contentType.name() + ':' + #id", unless = "#result == null")
    @Transactional(readOnly = true)
    public ContentDto getContent(ContentType contentType, Long id) {
        return switch (contentType) {
            case ARTICLE -> articleRepository.findById(id).map(this::toArticleDto)
                    .orElseThrow(() -> new NotFoundException("Article with id %d not found".formatted(id)));
            case VIDEO -> videoRepository.findById(id).map(this::toVideoDto)
                    .orElseThrow(() -> new NotFoundException("Video with id %d not found".formatted(id)));
            case PODCAST -> podcastRepository.findById(id).map(this::toPodcastDto)
                    .orElseThrow(() -> new NotFoundException("Podcast with id %d not found".formatted(id)));
        };
    }

    private ContentDto toArticleDto(Article article) {
        ContentDto dto = baseDto(ContentType.ARTICLE, article.getId(), article.getTitle());
        dto.setAuthor(article.getAuthor());
        dto.setText(article.getContent());
        dto.setPublishedAt(article.getPublishedAt());
        return dto;
    }

    private ContentDto toVideoDto(Video video) {
        ContentDto dto = baseDto(ContentType.VIDEO, video.getId(), video.getTitle());
        dto.setUrl(video.getUrl());
        dto.setDurationSeconds(video.getDurationSeconds());
        return dto;
    }

    private ContentDto toPodcastDto(Podcast podcast) {
        ContentDto dto = baseDto(ContentType.PODCAST, podcast.getId(), podcast.getTitle());
        dto.setEpisodes(podcast.getEpisodes().stream()
                .map(this::toEpisodeDto)
                .toList());
        return dto;
    }

    private ContentEpisodeDto toEpisodeDto(PodcastEpisode episode) {
        ContentEpisodeDto dto = new ContentEpisodeDto();
        dto.setId(episode.getId());
        dto.setEpisodeNumber(episode.getEpisodeNumber());
        dto.setTitle(episode.getTitle());
        dto.setAudioUrl(episode.getAudioUrl());
        dto.setDurationSeconds(episode.getDurationSeconds());
        return dto;
    }

    private ContentDto baseDto(ContentType contentType, Long id, String title) {
        ContentDto dto = new ContentDto();
        dto.setContentType(contentType.name());
        dto.setId(id);
        dto.setTitle(title);
        return dto;
    }
}
