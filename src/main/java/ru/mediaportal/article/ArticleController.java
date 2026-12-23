package ru.mediaportal.article;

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
@RequestMapping(value = "/api/articles", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Статьи")
public class ArticleController {
    private final ArticleService service;
    private final PopularityService popularityService;

    public ArticleController(ArticleService service, PopularityService popularityService) {
        this.service = service;
        this.popularityService = popularityService;
    }

    @PostMapping
    @Operation(summary = "Создать материал")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ArticleDto.Response> create(@Valid @RequestBody ArticleDto.Request request) {
        ArticleDto.Response response = service.create(request);
        return ResponseEntity.created(URI.create("/api/articles/" + response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "Получить список материалов")
    public List<ArticleDto.Response> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить материал по ID и засчитать просмотр")
    public ArticleDto.Response findById(@PathVariable long id) {
        ArticleDto.Response response = service.findById(id);
        popularityService.recordView(ContentType.ARTICLE, id);
        return response;
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить материал по ID")
    public ArticleDto.Response update(@PathVariable long id, @Valid @RequestBody ArticleDto.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить материал по ID")
    public void delete(@PathVariable long id) {
        service.delete(id);
        popularityService.remove(ContentType.ARTICLE, id);
    }
}
