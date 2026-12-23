package ru.mediaportal.podcast;

import ru.mediaportal.common.ContentNotFoundException;
import ru.mediaportal.common.InvalidContentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PodcastServiceTest {
    @Mock
    PodcastRepository repository;

    @InjectMocks
    PodcastService service;

    @Test
    void createsPodcastWithEpisodesSortedByNumber() {
        when(repository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var request = new PodcastDto.Request("Медиа", List.of(episode(2, "Второй"), episode(1, "Первый")));

        assertThat(service.create(request).episodes())
                .extracting(PodcastDto.EpisodeResponse::number).containsExactly(1, 2);
    }

    @Test
    void rejectsDuplicateEpisodeNumbers() {
        var request = new PodcastDto.Request("Медиа", List.of(episode(1, "Первый"), episode(1, "Другой")));

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(InvalidContentException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void updateKeepsMatchingEpisodeAndRemovesObsoleteEpisode() {
        var podcast = new Podcast("Старое название");
        podcast.addEpisode(1, "Первый", "https://example.com/episode.mp3", 60);
        podcast.addEpisode(2, "Второй", "https://example.com/episode.mp3", 60);
        PodcastEpisode first = podcast.getEpisodes().getFirst();
        when(repository.findById(1L)).thenReturn(Optional.of(podcast));

        var response = service.update(1L,
                new PodcastDto.Request("Новое название", List.of(episode(1, "Новый первый"), episode(3, "Третий"))));

        assertThat(response.title()).isEqualTo("Новое название");
        assertThat(response.episodes()).extracting(PodcastDto.EpisodeResponse::number).containsExactly(1, 3);
        assertThat(first.getTitle()).isEqualTo("Новый первый");
        assertThat(podcast.getEpisodes()).contains(first);
    }

    @Test
    void throwsWhenPodcastDoesNotExist() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ContentNotFoundException.class);
    }

    private PodcastDto.EpisodeRequest episode(int number, String title) {
        return new PodcastDto.EpisodeRequest(number, title, "https://example.com/episode.mp3", 60);
    }
}
