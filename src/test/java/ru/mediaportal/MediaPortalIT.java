package ru.mediaportal;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MediaPortalIT {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired StringRedisTemplate redis;

    @BeforeEach
    void clearData() {
        jdbc.execute("TRUNCATE articles, videos, podcasts, podcast_episodes RESTART IDENTITY CASCADE");
        var keys = redis.keys("media:*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
        }
    }

    @Test
    void articleCrudCacheAndViews() throws Exception {
        String article = """
                {"title":"Новости","text":"Текст статьи","author":"Анна","publicationDate":"2026-01-15"}
                """;
        long id = create("/api/articles", article);
        String url = "/api/articles/" + id;
        String cacheKey = "media:cache:articles::" + id;

        mvc.perform(get("/api/articles")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.publicationDate").value("2026-01-15"));
        assertThat(redis.hasKey(cacheKey)).isTrue();
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Новости"));
        mvc.perform(get("/api/popular")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contentType").value("ARTICLE"))
                .andExpect(jsonPath("$[0].views").value(2));

        mvc.perform(put(url).contentType(APPLICATION_JSON).content(article.replace("Новости", "Обновлено")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Обновлено"));
        assertThat(redis.hasKey(cacheKey)).isFalse();
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Обновлено"));
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        assertThat(redis.hasKey(cacheKey)).isFalse();
        mvc.perform(get(url)).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mvc.perform(get("/api/popular")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void videoCrud() throws Exception {
        String video = """
                {"title":"Видео","url":"https://example.com/video.mp4","durationSeconds":120}
                """;
        long id = create("/api/videos", video);
        String url = "/api/videos/" + id;

        mvc.perform(get("/api/videos")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.durationSeconds").value(120));
        mvc.perform(put(url).contentType(APPLICATION_JSON).content(video.replace("120", "180")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durationSeconds").value(180));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.durationSeconds").value(180));
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void podcastCrudAndEpisodeLifecycle() throws Exception {
        long id = create("/api/podcasts", """
                {"title":"Подкаст","episodes":[
                    {"number":2,"title":"Второй","audioUrl":"https://example.com/2.mp3","durationSeconds":90},
                    {"number":1,"title":"Первый","audioUrl":"https://example.com/1.mp3","durationSeconds":60}
                ]}
                """);
        String url = "/api/podcasts/" + id;
        mvc.perform(get("/api/podcasts")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].episodes.length()").value(2));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.episodes[0].number").value(1));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.episodes[1].number").value(2));
        mvc.perform(put(url).contentType(APPLICATION_JSON).content("""
                {"title":"Новый","episodes":[
                    {"number":1,"title":"Обновленный","audioUrl":"https://example.com/1.mp3","durationSeconds":100},
                    {"number":3,"title":"Третий","audioUrl":"https://example.com/3.mp3","durationSeconds":80}
                ]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.episodes[1].number").value(3));
        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.episodes[0].title").value("Обновленный"));
        assertThat(jdbc.queryForList("SELECT episode_number FROM podcast_episodes ORDER BY episode_number", Integer.class))
                .containsExactly(1, 3);
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM podcast_episodes", Long.class)).isZero();
    }

    @Test
    void rejectsInvalidInputAndMissingResources() throws Exception {
        mvc.perform(post("/api/articles").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.title").exists());
        mvc.perform(post("/api/videos").contentType(APPLICATION_JSON)
                        .content("{\"title\":\"Видео\",\"url\":\"invalid\",\"durationSeconds\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.url").exists())
                .andExpect(jsonPath("$.fieldErrors.durationSeconds").exists());
        mvc.perform(post("/api/podcasts").contentType(APPLICATION_JSON)
                        .content("{\"title\":\"Подкаст\",\"episodes\":[{\"number\":0}]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors['episodes[0].number']").exists());
        mvc.perform(post("/api/podcasts").contentType(APPLICATION_JSON).content("""
                {"title":"Подкаст","episodes":[
                    {"number":1,"title":"Первый","audioUrl":"https://example.com/1.mp3","durationSeconds":60},
                    {"number":1,"title":"Дубликат","audioUrl":"https://example.com/2.mp3","durationSeconds":60}
                ]}
                """)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(get("/api/articles/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.path").value("/api/articles/abc"));
        mvc.perform(delete("/api/videos/999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/podcasts/999").contentType(APPLICATION_JSON)
                        .content("{\"title\":\"Нет такого\",\"episodes\":[]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rankingSeparatesContentTypesAndLimitsToTen() throws Exception {
        String video = "{\"title\":\"Видео\",\"url\":\"https://example.com/video.mp4\",\"durationSeconds\":120}";
        for (int i = 0; i < 11; i++) {
            long id = create("/api/videos", video);
            mvc.perform(get("/api/videos/" + id)).andExpect(status().isOk());
        }
        long podcastId = create("/api/podcasts", "{\"title\":\"Подкаст\",\"episodes\":[]}");
        for (int i = 0; i < 3; i++) {
            mvc.perform(get("/api/podcasts/" + podcastId)).andExpect(status().isOk());
        }

        mvc.perform(get("/api/popular")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].contentType").value("PODCAST"))
                .andExpect(jsonPath("$[0].contentId").value(podcastId))
                .andExpect(jsonPath("$[0].views").value(3))
                .andExpect(jsonPath("$[1].views").value(1));
    }

    @Test
    void publishesOpenApiDocumentation() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/articles']").exists())
                .andExpect(jsonPath("$.paths['/api/videos']").exists())
                .andExpect(jsonPath("$.paths['/api/podcasts']").exists())
                .andExpect(jsonPath("$.paths['/api/popular']").exists())
                .andExpect(jsonPath("$.components.schemas.ArticleRequest.properties.publicationDate").exists())
                .andExpect(jsonPath("$.components.schemas.VideoRequest.properties.durationSeconds").exists())
                .andExpect(jsonPath("$.components.schemas.PodcastRequest.properties.episodes").exists())
                .andExpect(jsonPath("$.components.schemas.ApiError.properties.fieldErrors").exists())
                .andExpect(jsonPath("$.paths['/api/articles/{id}'].get.responses['404']").exists());
    }

    private long create(String url, String json) throws Exception {
        var response = mvc.perform(post(url).contentType(APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andReturn().getResponse();
        long id = mapper.readTree(response.getContentAsByteArray()).get("id").asLong();
        assertThat(response.getHeader("Location")).isEqualTo(url + "/" + id);
        return id;
    }
}
