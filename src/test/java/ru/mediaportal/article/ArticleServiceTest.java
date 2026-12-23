package ru.mediaportal.article;

import ru.mediaportal.common.ContentNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {
    @Mock
    ArticleRepository repository;

    @InjectMocks
    ArticleService service;

    @Test
    void createsArticleAndMapsResponse() {
        var date = LocalDate.of(2026, 1, 15);
        var request = new ArticleDto.Request("Новости", "Текст", "Анна", date);
        when(repository.save(any(Article.class))).thenAnswer(invocation -> {
            Article article = invocation.getArgument(0);
            ReflectionTestUtils.setField(article, "id", 1L);
            return article;
        });

        assertThat(service.create(request))
                .isEqualTo(new ArticleDto.Response(1L, "Новости", "Текст", "Анна", date));
    }

    @Test
    void updatesExistingArticle() {
        var article = new Article("Старый", "Текст", "Анна", LocalDate.of(2026, 1, 15));
        ReflectionTestUtils.setField(article, "id", 1L);
        when(repository.findById(1L)).thenReturn(Optional.of(article));
        var request = new ArticleDto.Request("Новый", "Обновление", "Иван", LocalDate.of(2026, 1, 16));

        assertThat(service.update(1L, request).title()).isEqualTo("Новый");
        assertThat(article.getText()).isEqualTo("Обновление");
        assertThat(article.getAuthor()).isEqualTo("Иван");
        assertThat(article.getPublicationDate()).isEqualTo(request.publicationDate());
    }

    @Test
    void throwsWhenArticleDoesNotExist() {
        when(repository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(10L)).isInstanceOf(ContentNotFoundException.class);
        assertThatThrownBy(() -> service.delete(10L)).isInstanceOf(ContentNotFoundException.class);
        verify(repository, never()).delete(any());
    }
}
