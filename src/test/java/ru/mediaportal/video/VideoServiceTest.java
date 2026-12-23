package ru.mediaportal.video;

import ru.mediaportal.common.ContentNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {
    @Mock
    VideoRepository repository;

    @InjectMocks
    VideoService service;

    @Test
    void createsVideoWithDuration() {
        when(repository.save(any(Video.class))).thenAnswer(invocation -> {
            Video video = invocation.getArgument(0);
            ReflectionTestUtils.setField(video, "id", 7L);
            return video;
        });
        var request = new VideoDto.Request("Репортаж", "https://example.com/v.mp4", 120);

        assertThat(service.create(request)).isEqualTo(
                new VideoDto.Response(7L, request.title(), request.url(), request.durationSeconds()));
    }

    @Test
    void deletesExistingVideo() {
        var video = new Video("Репортаж", "https://example.com/v.mp4", 120);
        when(repository.findById(7L)).thenReturn(Optional.of(video));

        service.delete(7L);

        verify(repository).delete(video);
    }

    @Test
    void missingVideoCannotBeUpdated() {
        when(repository.findById(7L)).thenReturn(Optional.empty());
        var request = new VideoDto.Request("Репортаж", "https://example.com/v.mp4", 120);

        assertThatThrownBy(() -> service.update(7L, request))
                .isInstanceOf(ContentNotFoundException.class);
    }
}
