package ru.mediaportal.podcast;

import ru.mediaportal.popularity.ContentType;
import ru.mediaportal.popularity.PopularityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(value = "/api/podcasts", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Подкасты")
public class PodcastController {
    private final PodcastService service;
    private final PopularityService popularityService;

    public PodcastController(PodcastService service, PopularityService popularityService) {
        this.service = service;
        this.popularityService = popularityService;
    }

    @PostMapping
    @Operation(summary = "Создать материал")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<PodcastDto.Response> create(@Valid @RequestBody PodcastDto.Request request) {
        PodcastDto.Response response = service.create(request);
        return ResponseEntity.created(URI.create("/api/podcasts/" + response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "Получить список материалов")
    public List<PodcastDto.Response> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить материал по ID и засчитать просмотр")
    public PodcastDto.Response findById(@PathVariable long id) {
        PodcastDto.Response response = service.findById(id);
        popularityService.recordView(ContentType.PODCAST, id);
        return response;
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить материал по ID")
    public PodcastDto.Response update(@PathVariable long id, @Valid @RequestBody PodcastDto.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить материал по ID")
    public void delete(@PathVariable long id) {
        service.delete(id);
        popularityService.remove(ContentType.PODCAST, id);
    }
}
