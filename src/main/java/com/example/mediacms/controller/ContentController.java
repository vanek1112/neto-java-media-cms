package com.example.mediacms.controller;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.CommentRequest;
import com.example.mediacms.dto.CommentResponse;
import com.example.mediacms.dto.ContentDto;
import com.example.mediacms.dto.PopularEntry;
import com.example.mediacms.dto.ViewResponse;
import com.example.mediacms.exception.BadRequestException;
import com.example.mediacms.service.CommentService;
import com.example.mediacms.service.ContentService;
import com.example.mediacms.service.RatingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/content")
@Tag(name = "Content & comments", description = "Сквозное чтение контента, комментарии (MongoDB), просмотры и рейтинг (Redis)")
public class ContentController {

    private final ContentService contentService;
    private final CommentService commentService;
    private final RatingService ratingService;

    public ContentController(ContentService contentService, CommentService commentService, RatingService ratingService) {
        this.contentService = contentService;
        this.commentService = commentService;
        this.ratingService = ratingService;
    }

    @GetMapping("/{type}/{id}")
    public ContentDto getContent(@PathVariable String type, @PathVariable Long id) {
        return contentService.getContent(ContentType.fromString(type), id);
    }

    @PostMapping("/{type}/{id}/view")
    public ViewResponse registerView(@PathVariable String type, @PathVariable Long id) {
        return ratingService.registerView(ContentType.fromString(type), id);
    }

    @GetMapping("/popular")
    public List<PopularEntry> popular(@RequestParam(defaultValue = "hour") String period,
                                      @RequestParam(defaultValue = "10") int limit) {
        if (!"hour".equalsIgnoreCase(period)) {
            throw new BadRequestException("Unsupported period: '%s'. Supported values: hour".formatted(period));
        }
        return ratingService.topForCurrentHour(limit);
    }

    @GetMapping("/{type}/{id}/comments")
    public List<CommentResponse> getComments(@PathVariable String type, @PathVariable String id) {
        return commentService.getTree(ContentType.fromString(type), id);
    }

    @PostMapping("/{type}/{id}/comments")
    public ResponseEntity<CommentResponse> createComment(@PathVariable String type, @PathVariable String id,
                                                         @Valid @RequestBody CommentRequest request) {
        CommentResponse created = commentService.create(ContentType.fromString(type), id, request);
        return ResponseEntity
                .created(URI.create("/api/content/%s/%s/comments/%s".formatted(type, id, created.id())))
                .body(created);
    }

    @PostMapping("/{type}/{id}/comments/{commentId}/replies")
    public ResponseEntity<CommentResponse> addReply(@PathVariable String type, @PathVariable String id,
                                                    @PathVariable String commentId,
                                                    @Valid @RequestBody CommentRequest request) {
        CommentResponse created = commentService.addReply(ContentType.fromString(type), id, commentId, request);
        return ResponseEntity
                .created(URI.create("/api/content/%s/%s/comments/%s".formatted(type, id, created.id())))
                .body(created);
    }
}
