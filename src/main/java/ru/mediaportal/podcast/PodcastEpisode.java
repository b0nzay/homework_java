package ru.mediaportal.podcast;

import jakarta.persistence.*;

@Entity
@Table(name = "podcast_episodes")
public class PodcastEpisode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "podcast_id", nullable = false)
    private Podcast podcast;

    @Column(name = "episode_number", nullable = false)
    private Integer number;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2048)
    private String audioUrl;

    @Column(nullable = false)
    private Integer durationSeconds;

    protected PodcastEpisode() {
    }

    PodcastEpisode(Podcast podcast, Integer number, String title, String audioUrl, Integer durationSeconds) {
        this.podcast = podcast;
        this.number = number;
        update(title, audioUrl, durationSeconds);
    }

    public void update(String title, String audioUrl, Integer durationSeconds) {
        this.title = title;
        this.audioUrl = audioUrl;
        this.durationSeconds = durationSeconds;
    }

    void detach() {
        this.podcast = null;
    }

    public Integer getNumber() {
        return number;
    }

    public String getTitle() {
        return title;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }
}
