package ru.mediaportal.video;

import ru.mediaportal.common.ContentNotFoundException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VideoService {
    private final VideoRepository repository;

    public VideoService(VideoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public VideoDto.Response create(VideoDto.Request request) {
        Video entity = new Video(request.title(), request.url(), request.durationSeconds());
        return toResponse(repository.save(entity));
    }

    public List<VideoDto.Response> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Cacheable("videos")
    public VideoDto.Response findById(long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    @CacheEvict(value = "videos", key = "#id")
    public VideoDto.Response update(long id, VideoDto.Request request) {
        Video entity = getEntity(id);
        entity.update(request.title(), request.url(), request.durationSeconds());
        return toResponse(entity);
    }

    @Transactional
    @CacheEvict(value = "videos", key = "#id")
    public void delete(long id) {
        repository.delete(getEntity(id));
    }

    private Video getEntity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ContentNotFoundException("Видео", id));
    }

    private VideoDto.Response toResponse(Video entity) {
        return new VideoDto.Response(entity.getId(), entity.getTitle(), entity.getUrl(), entity.getDurationSeconds());
    }
}
