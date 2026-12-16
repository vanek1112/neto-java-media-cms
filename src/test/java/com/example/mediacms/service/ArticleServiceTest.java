package com.example.mediacms.service;

import com.example.mediacms.dto.ArticleRequest;
import com.example.mediacms.dto.ArticleResponse;
import com.example.mediacms.entity.Article;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.ArticleRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    private ArticleService articleService;

    @BeforeEach
    void setUp() {
        articleService = new ArticleService(articleRepository);
    }

    private static Article article(Long id, String title) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setContent("Text of " + title);
        article.setAuthor("Author");
        article.setPublishedAt(OffsetDateTime.now());
        return article;
    }

    @Test
    void createFillsDefaultPublishedAtAndReturnsMappedDto() {
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> {
            Article toSave = invocation.getArgument(0);
            toSave.setId(1L);
            return toSave;
        });

        ArticleResponse response = articleService.create(new ArticleRequest("Title", "Text", "Author", null));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.title()).isEqualTo("Title");
        assertThat(response.publishedAt()).isNotNull();
    }

    @Test
    void createKeepsExplicitPublishedAt() {
        OffsetDateTime publishedAt = OffsetDateTime.parse("2026-01-15T10:00:00Z");
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> {
            Article toSave = invocation.getArgument(0);
            toSave.setId(2L);
            return toSave;
        });

        ArticleResponse response = articleService.create(new ArticleRequest("Title", "Text", "Author", publishedAt));

        assertThat(response.publishedAt()).isEqualTo(publishedAt);
    }

    @Test
    void findByIdReturnsMappedArticle() {
        when(articleRepository.findById(5L)).thenReturn(Optional.of(article(5L, "Existing")));

        ArticleResponse response = articleService.findById(5L);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.title()).isEqualTo("Existing");
        assertThat(response.author()).isEqualTo("Author");
    }

    @Test
    void findByIdThrowsNotFoundExceptionWhenMissing() {
        when(articleRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.findById(42L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void findAllReturnsAllMappedArticles() {
        when(articleRepository.findAll()).thenReturn(List.of(article(1L, "One"), article(2L, "Two")));

        List<ArticleResponse> all = articleService.findAll();

        assertThat(all).hasSize(2);
        assertThat(all).extracting(ArticleResponse::title).containsExactly("One", "Two");
    }

    @Test
    void updateAppliesChangesToExistingArticle() {
        Article existing = article(3L, "Old title");
        when(articleRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArticleResponse updated = articleService.update(3L,
                new ArticleRequest("New title", "New text", "New author", null));

        assertThat(updated.title()).isEqualTo("New title");
        assertThat(updated.author()).isEqualTo("New author");
        assertThat(existing.getPublishedAt()).isNotNull();
    }

    @Test
    void updateThrowsNotFoundExceptionWhenMissing() {
        when(articleRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.update(7L,
                new ArticleRequest("T", "C", "A", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRemovesExistingArticle() {
        when(articleRepository.existsById(1L)).thenReturn(true);

        articleService.delete(1L);

        verify(articleRepository).deleteById(1L);
    }

    @Test
    void deleteThrowsNotFoundExceptionWhenMissing() {
        when(articleRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> articleService.delete(99L))
                .isInstanceOf(NotFoundException.class);

        verify(articleRepository, never()).deleteById(99L);
    }
}
