package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.CommentRequest;
import com.example.mediacms.dto.CommentResponse;
import com.example.mediacms.exception.BadRequestException;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.mongodb.Comment;
import com.example.mediacms.mongodb.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentExistenceService contentExistenceService;

    private CommentService commentService;

    @BeforeEach
    void setUp() {
        commentService = new CommentService(commentRepository, contentExistenceService);
    }

    private static Comment comment(String id, String contentType, String contentId, String author, String text) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setContentType(contentType);
        comment.setContentId(contentId);
        comment.setAuthor(author);
        comment.setText(text);
        return comment;
    }

    @Test
    void createChecksContentExistsAndSavesComment() {
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CommentRequest request = new CommentRequest("Alice", "Great article!", Map.of("source", "web"));

        CommentResponse response = commentService.create(ContentType.ARTICLE, "7", request);

        verify(contentExistenceService).checkExists(ContentType.ARTICLE, 7L);
        verify(commentRepository).save(any(Comment.class));
        assertThat(response.id()).isNotBlank();
        assertThat(response.author()).isEqualTo("Alice");
        assertThat(response.metadata()).containsEntry("source", "web");
        assertThat(response.replies()).isEmpty();
    }

    @Test
    void createThrowsNotFoundWhenContentMissing() {
        doThrow(new NotFoundException("Article with id 99 not found"))
                .when(contentExistenceService).checkExists(ContentType.VIDEO, 99L);

        assertThatThrownBy(() -> commentService.create(ContentType.VIDEO, "99",
                new CommentRequest("Alice", "Hi", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void createRejectsNonNumericContentId() {
        assertThatThrownBy(() -> commentService.create(ContentType.ARTICLE, "not-a-number",
                new CommentRequest("Alice", "Hi", null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void addReplyAppendsReplyToRootComment() {
        Comment root = comment("root", "ARTICLE", "7", "Alice", "Root comment");
        when(commentRepository.findById("root")).thenReturn(Optional.of(root));

        CommentResponse reply = commentService.addReply(ContentType.ARTICLE, "7", "root",
                new CommentRequest("Bob", "Reply text", null));

        assertThat(root.getReplies()).hasSize(1);
        assertThat(root.getReplies().get(0).getText()).isEqualTo("Reply text");
        verify(commentRepository).save(root);
        assertThat(reply.id()).isNotBlank();
    }

    @Test
    void addReplySupportsReplyToNestedReply() {
        Comment root = comment("root", "ARTICLE", "7", "Alice", "Root comment");
        Comment nested = comment("nested", "ARTICLE", "7", "Bob", "Nested comment");
        root.getReplies().add(nested);
        when(commentRepository.findById("nested")).thenReturn(Optional.of(root));

        commentService.addReply(ContentType.ARTICLE, "7", "nested",
                new CommentRequest("Carol", "Deep reply", null));

        assertThat(nested.getReplies()).hasSize(1);
        assertThat(nested.getReplies().get(0).getAuthor()).isEqualTo("Carol");
        verify(commentRepository).save(root);
    }

    @Test
    void addReplyThrowsNotFoundWhenCommentMissing() {
        when(commentRepository.findById("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.addReply(ContentType.ARTICLE, "7", "ghost",
                new CommentRequest("Bob", "Hi", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void addReplyThrowsNotFoundWhenCommentBelongsToOtherContent() {
        Comment root = comment("root", "VIDEO", "3", "Alice", "Root comment");
        when(commentRepository.findById("root")).thenReturn(Optional.of(root));

        assertThatThrownBy(() -> commentService.addReply(ContentType.ARTICLE, "7", "root",
                new CommentRequest("Bob", "Hi", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getTreeReturnsCommentsWithNestedReplies() {
        Comment root = comment("root", "ARTICLE", "7", "Alice", "Root comment");
        Comment nested = comment("nested", "ARTICLE", "7", "Bob", "Nested comment");
        root.getReplies().add(nested);
        when(commentRepository.findByContentTypeAndContentIdOrderByCreatedAtAsc("ARTICLE", "7"))
                .thenReturn(List.of(root));

        List<CommentResponse> tree = commentService.getTree(ContentType.ARTICLE, "7");

        assertThat(tree).hasSize(1);
        assertThat(tree.get(0).replies()).hasSize(1);
        assertThat(tree.get(0).replies().get(0).text()).isEqualTo("Nested comment");
    }
}
