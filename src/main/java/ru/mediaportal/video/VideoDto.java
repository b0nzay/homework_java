package ru.mediaportal.video;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

public final class VideoDto {
    private VideoDto() {
    }

    @Schema(name = "VideoRequest")
    public record Request(
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 2048) @URL @Pattern(regexp = "(?i)^https?://.+") String url,
            @NotNull @Positive Integer durationSeconds) {
    }

    @Schema(name = "VideoResponse")
    public record Response(Long id, String title, String url, Integer durationSeconds) {
    }
}
