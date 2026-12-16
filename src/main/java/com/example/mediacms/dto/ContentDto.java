package com.example.mediacms.dto;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class ContentDto {

    private Long id;
    private String contentType;
    private String title;
    private String author;
    private String text;
    private String url;
    private Long durationSeconds;
    private OffsetDateTime publishedAt;
    private List<ContentEpisodeDto> episodes = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public OffsetDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(OffsetDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public List<ContentEpisodeDto> getEpisodes() {
        return episodes;
    }

    public void setEpisodes(List<ContentEpisodeDto> episodes) {
        this.episodes = episodes;
    }
}
