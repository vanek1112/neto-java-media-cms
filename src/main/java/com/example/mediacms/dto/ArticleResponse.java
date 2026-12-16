package com.example.mediacms.dto;

import com.example.mediacms.entity.Article;

import java.time.OffsetDateTime;

public record ArticleResponse(
        Long id,
        String title,
        String content,
        String author,
        OffsetDateTime publishedAt) {

    public static ArticleResponse from(Article article) {
        return new ArticleResponse(article.getId(), article.getTitle(), article.getContent(),
                article.getAuthor(), article.getPublishedAt());
    }
}
