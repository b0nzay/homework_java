package ru.mediaportal.article;

import ru.mediaportal.common.ContentNotFoundException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ArticleService {
    private final ArticleRepository repository;

    public ArticleService(ArticleRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ArticleDto.Response create(ArticleDto.Request request) {
        Article entity = new Article(request.title(), request.text(), request.author(), request.publicationDate());
        return toResponse(repository.save(entity));
    }

    public List<ArticleDto.Response> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Cacheable("articles")
    public ArticleDto.Response findById(long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    @CacheEvict(value = "articles", key = "#id")
    public ArticleDto.Response update(long id, ArticleDto.Request request) {
        Article entity = getEntity(id);
        entity.update(request.title(), request.text(), request.author(), request.publicationDate());
        return toResponse(entity);
    }

    @Transactional
    @CacheEvict(value = "articles", key = "#id")
    public void delete(long id) {
        repository.delete(getEntity(id));
    }

    private Article getEntity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ContentNotFoundException("Статья", id));
    }

    private ArticleDto.Response toResponse(Article entity) {
        return new ArticleDto.Response(entity.getId(), entity.getTitle(), entity.getText(), entity.getAuthor(), entity.getPublicationDate());
    }
}
