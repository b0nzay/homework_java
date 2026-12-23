package ru.mediaportal.podcast;

import ru.mediaportal.common.ContentNotFoundException;
import ru.mediaportal.common.InvalidContentException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class PodcastService {
    private final PodcastRepository repository;

    public PodcastService(PodcastRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public PodcastDto.Response create(PodcastDto.Request request) {
        Podcast podcast = new Podcast(request.title());
        updateEpisodes(podcast, request.episodes());
        return toResponse(repository.save(podcast));
    }

    public List<PodcastDto.Response> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Cacheable("podcasts")
    public PodcastDto.Response findById(long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    @CacheEvict(value = "podcasts", key = "#id")
    public PodcastDto.Response update(long id, PodcastDto.Request request) {
        Podcast podcast = getEntity(id);
        updateEpisodes(podcast, request.episodes());
        podcast.setTitle(request.title());
        return toResponse(podcast);
    }

    @Transactional
    @CacheEvict(value = "podcasts", key = "#id")
    public void delete(long id) {
        repository.delete(getEntity(id));
    }

    private Podcast getEntity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ContentNotFoundException("Подкаст", id));
    }

    private void updateEpisodes(Podcast podcast, List<PodcastDto.EpisodeRequest> episodes) {
        Map<Integer, PodcastDto.EpisodeRequest> requested = new HashMap<>();
        for (PodcastDto.EpisodeRequest episode : episodes) {
            if (requested.putIfAbsent(episode.number(), episode) != null) {
                throw new InvalidContentException("Номера эпизодов подкаста должны быть уникальными.");
            }
        }

        for (PodcastEpisode existing : podcast.getEpisodes()) {
            PodcastDto.EpisodeRequest episode = requested.remove(existing.getNumber());
            if (episode == null) {
                podcast.removeEpisode(existing);
            } else {
                existing.update(episode.title(), episode.audioUrl(), episode.durationSeconds());
            }
        }

        for (PodcastDto.EpisodeRequest episode : requested.values()) {
            podcast.addEpisode(episode.number(), episode.title(), episode.audioUrl(), episode.durationSeconds());
        }
    }

    private PodcastDto.Response toResponse(Podcast podcast) {
        List<PodcastDto.EpisodeResponse> episodes = podcast.getEpisodes().stream()
                .sorted(Comparator.comparing(PodcastEpisode::getNumber))
                .map(episode -> new PodcastDto.EpisodeResponse(episode.getNumber(), episode.getTitle(),
                        episode.getAudioUrl(), episode.getDurationSeconds()))
                .toList();
        return new PodcastDto.Response(podcast.getId(), podcast.getTitle(), episodes);
    }
}
