package ru.mediaportal.podcast;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "podcasts")
public class Podcast {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @OneToMany(mappedBy = "podcast", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number ASC")
    private List<PodcastEpisode> episodes = new ArrayList<>();

    protected Podcast() {
    }

    public Podcast(String title) {
        this.title = title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void addEpisode(Integer number, String title, String audioUrl, Integer durationSeconds) {
        episodes.add(new PodcastEpisode(this, number, title, audioUrl, durationSeconds));
    }

    public void removeEpisode(PodcastEpisode episode) {
        episodes.remove(episode);
        episode.detach();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public List<PodcastEpisode> getEpisodes() {
        return List.copyOf(episodes);
    }
}
