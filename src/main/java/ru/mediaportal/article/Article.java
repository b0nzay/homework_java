package ru.mediaportal.article;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "articles")
public class Article {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false)
    private LocalDate publicationDate;

    protected Article() {
    }

    public Article(String title, String text, String author, LocalDate publicationDate) {
        update(title, text, author, publicationDate);
    }

    public void update(String title, String text, String author, LocalDate publicationDate) {
        this.title = title;
        this.text = text;
        this.author = author;
        this.publicationDate = publicationDate;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }

    public String getAuthor() {
        return author;
    }

    public LocalDate getPublicationDate() {
        return publicationDate;
    }
}
