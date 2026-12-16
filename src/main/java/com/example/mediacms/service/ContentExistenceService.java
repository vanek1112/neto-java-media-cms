package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.exception.NotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ContentExistenceService {

    private final ArticleService articleService;
    private final VideoService videoService;
    private final PodcastService podcastService;

    public ContentExistenceService(ArticleService articleService, VideoService videoService,
                                   PodcastService podcastService) {
        this.articleService = articleService;
        this.videoService = videoService;
        this.podcastService = podcastService;
    }

    public void checkExists(ContentType type, Long contentId) {
        boolean exists = switch (type) {
            case ARTICLE -> articleService.existsById(contentId);
            case VIDEO -> videoService.existsById(contentId);
            case PODCAST -> podcastService.existsById(contentId);
        };
        if (!exists) {
            throw new NotFoundException("%s with id %d not found".formatted(type, contentId));
        }
    }
}
