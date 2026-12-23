package ru.mediaportal.video;

import jakarta.persistence.*;

@Entity
@Table(name = "videos")
public class Video {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(nullable = false)
    private Integer durationSeconds;

    protected Video() {
    }

    public Video(String title, String url, Integer durationSeconds) {
        update(title, url, durationSeconds);
    }

    public void update(String title, String url, Integer durationSeconds) {
        this.title = title;
        this.url = url;
        this.durationSeconds = durationSeconds;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }
}
