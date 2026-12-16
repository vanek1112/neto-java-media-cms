package com.example.mediacms.service;

import com.example.mediacms.dto.ArticleRequest;
import com.example.mediacms.dto.ArticleResponse;
import com.example.mediacms.entity.Article;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.ArticleRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;

    public ArticleService(ArticleRepository articleRepository) {
        this.articleRepository = articleRepository;
    }

    @Transactional(readOnly = true)
    public List<ArticleResponse> findAll() {
        return articleRepository.findAll().stream()
                .map(ArticleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ArticleResponse findById(Long id) {
        return ArticleResponse.from(getEntity(id));
    }

    @Transactional
    public ArticleResponse create(ArticleRequest request) {
        Article article = new Article();
        apply(article, request);
        if (request.publishedAt() == null) {
            article.setPublishedAt(OffsetDateTime.now());
        }
        return ArticleResponse.from(articleRepository.save(article));
    }

    @CacheEvict(cacheNames = "content", key = "'ARTICLE:' + #id")
    @Transactional
    public ArticleResponse update(Long id, ArticleRequest request) {
        Article article = getEntity(id);
        apply(article, request);
        return ArticleResponse.from(articleRepository.save(article));
    }

    @CacheEvict(cacheNames = "content", key = "'ARTICLE:' + #id")
    @Transactional
    public void delete(Long id) {
        if (!articleRepository.existsById(id)) {
            throw new NotFoundException("Article with id %d not found".formatted(id));
        }
        articleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return articleRepository.existsById(id);
    }

    private Article getEntity(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Article with id %d not found".formatted(id)));
    }

    private void apply(Article article, ArticleRequest request) {
        article.setTitle(request.title());
        article.setContent(request.content());
        article.setAuthor(request.author());
        if (request.publishedAt() != null) {
            article.setPublishedAt(request.publishedAt());
        }
    }
}
