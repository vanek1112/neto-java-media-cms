package com.example.mediacms.dto;

import com.example.mediacms.mongodb.Comment;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CommentResponse(
        String id,
        String contentType,
        String contentId,
        String author,
        String text,
        Instant createdAt,
        Map<String, Object> metadata,
        List<CommentResponse> replies) {

    public static CommentResponse from(Comment comment) {
        List<CommentResponse> replies = comment.getReplies() == null
                ? List.of()
                : comment.getReplies().stream().map(CommentResponse::from).toList();
        return new CommentResponse(comment.getId(), comment.getContentType(), comment.getContentId(),
                comment.getAuthor(), comment.getText(), comment.getCreatedAt(), comment.getMetadata(), replies);
    }
}
