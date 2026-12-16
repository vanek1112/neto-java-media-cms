package com.example.mediacms.service;

import com.example.mediacms.dto.VideoRequest;
import com.example.mediacms.dto.VideoResponse;
import com.example.mediacms.entity.Video;
import com.example.mediacms.exception.NotFoundException;
import com.example.mediacms.repository.VideoRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VideoService {

    private final VideoRepository videoRepository;

    public VideoService(VideoRepository videoRepository) {
        this.videoRepository = videoRepository;
    }

    @Transactional(readOnly = true)
    public List<VideoResponse> findAll() {
        return videoRepository.findAll().stream()
                .map(VideoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VideoResponse findById(Long id) {
        return VideoResponse.from(getEntity(id));
    }

    @Transactional
    public VideoResponse create(VideoRequest request) {
        Video video = new Video();
        apply(video, request);
        return VideoResponse.from(videoRepository.save(video));
    }

    @CacheEvict(cacheNames = "content", key = "'VIDEO:' + #id")
    @Transactional
    public VideoResponse update(Long id, VideoRequest request) {
        Video video = getEntity(id);
        apply(video, request);
        return VideoResponse.from(videoRepository.save(video));
    }

    @CacheEvict(cacheNames = "content", key = "'VIDEO:' + #id")
    @Transactional
    public void delete(Long id) {
        if (!videoRepository.existsById(id)) {
            throw new NotFoundException("Video with id %d not found".formatted(id));
        }
        videoRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return videoRepository.existsById(id);
    }

    private Video getEntity(Long id) {
        return videoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Video with id %d not found".formatted(id)));
    }

    private void apply(Video video, VideoRequest request) {
        video.setTitle(request.title());
        video.setUrl(request.url());
        video.setDurationSeconds(request.durationSeconds());
    }
}
