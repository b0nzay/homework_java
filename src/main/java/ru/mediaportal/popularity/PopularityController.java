package ru.mediaportal.popularity;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(value = "/api/popular", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Популярный контент")
public class PopularityController {
    private final PopularityService popularityService;

    public PopularityController(PopularityService popularityService) {
        this.popularityService = popularityService;
    }

    @GetMapping
    @Operation(summary = "10 самых просматриваемых материалов за текущий час UTC")
    public List<PopularContent> top10() {
        return popularityService.top10();
    }
}
