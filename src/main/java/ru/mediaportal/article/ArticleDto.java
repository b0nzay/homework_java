package ru.mediaportal.article;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class ArticleDto {
    private ArticleDto() {
    }

    @Schema(name = "ArticleRequest")
    public record Request(
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 100000) String text,
            @NotBlank @Size(max = 255) String author,
            @NotNull LocalDate publicationDate) {
    }

    @Schema(name = "ArticleResponse")
    public record Response(Long id, String title, String text, String author, LocalDate publicationDate) {
    }
}
