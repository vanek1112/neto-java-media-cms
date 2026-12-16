package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.CommentRequest;
import com.example.mediacms.dto.CommentResponse;
import com.example.mediacms.exception.BadRequestException;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.mongodb.Comment;
import com.example.mediacms.mongodb.CommentRepository;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final ContentExistenceService contentExistenceService;

    public CommentService(CommentRepository commentRepository, ContentExistenceService contentExistenceService) {
        this.commentRepository = commentRepository;
        this.contentExistenceService = contentExistenceService;
    }

    public CommentResponse create(ContentType contentType, String contentId, CommentRequest request) {
        Long parsedContentId = parseContentId(contentId);
        contentExistenceService.checkExists(contentType, parsedContentId);

        Comment comment = newComment(contentType, contentId, request);
        return CommentResponse.from(commentRepository.save(comment));
    }

    public CommentResponse addReply(ContentType contentType, String contentId, String commentId, CommentRequest request) {
        Long parsedContentId = parseContentId(contentId);
        contentExistenceService.checkExists(contentType, parsedContentId);

        Comment root = commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException("Comment with id '%s' not found".formatted(commentId)));
        if (!contentType.name().equals(root.getContentType()) || !contentId.equals(root.getContentId())) {
            throw new NotFoundException("Comment with id '%s' does not belong to %s '%s'"
                    .formatted(commentId, contentType.name().toLowerCase(), contentId));
        }
        Comment parent = findNode(root, commentId);
        if (parent == null) {
            throw new NotFoundException("Comment with id '%s' not found".formatted(commentId));
        }
        Comment reply = newComment(contentType, contentId, request);
        parent.getReplies().add(reply);
        commentRepository.save(root);
        return CommentResponse.from(reply);
    }

    public List<CommentResponse> getTree(ContentType contentType, String contentId) {
        return commentRepository
                .findByContentTypeAndContentIdOrderByCreatedAtAsc(contentType.name(), contentId)
                .stream()
                .map(CommentResponse::from)
                .toList();
    }

    private Comment newComment(ContentType contentType, String contentId, CommentRequest request) {
        Comment comment = new Comment();
        comment.setId(new ObjectId().toHexString());
        comment.setContentType(contentType.name());
        comment.setContentId(contentId);
        comment.setAuthor(request.author());
        comment.setText(request.text());
        comment.setMetadata(request.metadata());
        comment.setCreatedAt(Instant.now());
        return comment;
    }

    private Comment findNode(Comment node, String commentId) {
        if (node.getId().equals(commentId)) {
            return node;
        }
        return node.getReplies().stream()
                .map(reply -> findNode(reply, commentId))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private Long parseContentId(String contentId) {
        try {
            return Long.parseLong(contentId);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid content id: '%s'. Content id must be numeric".formatted(contentId));
        }
    }
}
