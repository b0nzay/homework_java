package ru.mediaportal.podcast;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.util.List;

public final class PodcastDto {
    private PodcastDto() {
    }

    @Schema(name = "PodcastRequest")
    public record Request(
            @NotBlank @Size(max = 255) String title,
            @NotNull List<@NotNull @Valid EpisodeRequest> episodes) {
    }

    @Schema(name = "PodcastEpisodeRequest")
    public record EpisodeRequest(
            @NotNull @Positive Integer number,
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 2048) @URL @Pattern(regexp = "(?i)^https?://.+") String audioUrl,
            @NotNull @Positive Integer durationSeconds) {
    }

    @Schema(name = "PodcastResponse")
    public record Response(Long id, String title, List<EpisodeResponse> episodes) {
    }

    @Schema(name = "PodcastEpisodeResponse")
    public record EpisodeResponse(Integer number, String title, String audioUrl, Integer durationSeconds) {
    }
}
