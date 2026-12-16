package com.example.mediacms.mongodb;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CommentRepository extends MongoRepository<Comment, String> {

    List<Comment> findByContentTypeAndContentIdOrderByCreatedAtAsc(String contentType, String contentId);
}
