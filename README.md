# Media Portal

Бэкенд системы управления контентом мультиформатного медиапортала. Поддерживает создание, чтение, обновление и удаление статей, видео и подкастов с эпизодами. Redis используется для кеширования материалов и рейтинга просмотров.

## Стек технологий

- Java 21, Spring Boot 3.5, Maven.
- Spring Web, Bean Validation, Spring Data JPA, Hibernate.
- PostgreSQL 16, Flyway.
- Redis 7, Spring Cache, Sorted Sets.
- Swagger UI / OpenAPI 3, JUnit 5, Mockito, Testcontainers.
- Docker, Docker Compose, Postman.

## Запуск через Docker Compose

Требуются Docker Engine (или Docker Desktop), Docker Compose v2 и доступ к Maven Central / Docker Hub при первой сборке. Из корня репозитория выполните:

```bash
docker compose up --build -d
```

Для наблюдения за запуском:

```bash
docker compose logs -f app
```

После появления строки `Started MediaPortalApplication` доступны:

| Сервис | Адрес |
|---|---|
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| PostgreSQL | localhost:5432, БД `media_portal`, пользователь и пароль `media` |
| Redis | localhost:6379 |

Спецификация API также доступна в репозитории в формате [OpenAPI JSON](docs/openapi.json).

Flyway автоматически создает таблицы на пустой БД. Hibernate только проверяет соответствие схемы благодаря `ddl-auto: validate`. Данные PostgreSQL и Redis сохраняются в именованных Docker-томах.

Остановка:

```bash
docker compose down
```

Полный сброс тестовых данных и томов (удаляет сохраненные материалы):

```bash
docker compose down -v
```

## REST API

Три ресурса имеют одинаковые операции CRUD.

| Метод | URL | Успешный статус |
|---|---|---|
| POST | /api/articles, /api/videos, /api/podcasts | 201 Created |
| GET | /api/articles, /api/videos, /api/podcasts | 200 OK |
| GET | /api/articles/{id}, /api/videos/{id}, /api/podcasts/{id} | 200 OK |
| PUT | /api/articles/{id}, /api/videos/{id}, /api/podcasts/{id} | 200 OK |
| DELETE | /api/articles/{id}, /api/videos/{id}, /api/podcasts/{id} | 204 No Content |
| GET | /api/popular | 200 OK |

POST возвращает созданный объект с ID и заголовок `Location`. PUT полностью обновляет содержимое ресурса. Все длительности задаются целым числом секунд, дата публикации – в формате ISO `YYYY-MM-DD`. URL должны использовать HTTP или HTTPS.

### Статья – POST /api/articles

```json
{
  "title": "Новости науки",
  "text": "Новая миссия успешно завершилась.",
  "author": "Анна Иванова",
  "publicationDate": "2026-01-15"
}
```

### Видео – POST /api/videos

```json
{
  "title": "Интервью",
  "url": "https://example.com/interview.mp4",
  "durationSeconds": 240
}
```

### Подкаст – POST /api/podcasts

```json
{
  "title": "Наука каждый день",
  "episodes": [
    {
      "number": 1,
      "title": "Первый эпизод",
      "audioUrl": "https://example.com/e1.mp3",
      "durationSeconds": 900
    }
  ]
}
```

Связь подкаста с эпизодами – One-to-Many / Many-to-One. Номера эпизодов положительны и уникальны в пределах подкаста. PUT принимает новый список эпизодов: существующие номера обновляются, новые добавляются, отсутствующие удаляются. Допускается пустой список `[]`. Удаление подкаста каскадно удаляет его эпизоды.

### Ошибки

API возвращает стандартные HTTP-статусы: 400 при ошибке валидации или некорректном JSON, 404 при отсутствии материала, 409 при нарушении ограничений целостности, 503 при недоступности Redis.

Пример ответа на запрос с пустым заголовком:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Проверьте входные данные.",
  "path": "/api/articles",
  "fieldErrors": {
    "title": "must not be blank"
  }
}
```

## Дополнительное задание – Redis

### Рейтинг популярности

Каждый успешный GET материала по ID увеличивает его счетчик, включая обращения к кешированной записи. Запрос списков и рейтинга просмотры не увеличивает.

- Материалы хранятся в Sorted Set `media:views:<начало часа в Unix seconds>`. Участник множества имеет вид `ARTICLE:42`, `VIDEO:42` или `PODCAST:42`.
- Redis выполняет атомарное увеличение счетчика `ZINCRBY` и установку срока хранения ключа в одной Lua-команде.
- `GET /api/popular` возвращает до 10 материалов по убыванию просмотров за текущий календарный час UTC (`ZREVRANGE WITHSCORES`).
- Новый час начинает новый рейтинг. Часовые ключи удаляются по истечении двух часов с начала соответствующего часа. Удаленный материал исключается из рейтинга.

Пример ответа:

```json
[
  {
    "contentType": "ARTICLE",
    "contentId": 1,
    "views": 3
  }
]
```

### Кеширование

Методы сервисного слоя для чтения по ID помечены `@Cacheable`. Ответы DTO сохраняются в Redis в JSON, отдельно для каждого типа контента, на 10 минут. Методы обновления и удаления используют `@CacheEvict`, а кеш-менеджер учитывает транзакции.

Ключи можно увидеть после успешного GET материала:

```bash
docker compose exec redis redis-cli --scan --pattern 'media:cache:*'
docker compose exec redis redis-cli --scan --pattern 'media:views:*'
```

## Демонстрационный сценарий

1. Запустите Compose, откройте Swagger UI.
2. Создайте статью, видео и подкаст с одним или несколькими эпизодами. Получите ID из каждого ответа.
3. Вызовите GET каждого ресурса по ID, затем несколько раз откройте статью. Вызовите `GET /api/popular` в том же часе UTC: статья окажется выше остальных.
4. Посмотрите ключи Redis указанными выше командами. Измените заголовок статьи через PUT, еще раз получите ее по ID и убедитесь, что возвращаются новые данные.
5. Обновите список эпизодов подкаста через PUT. Получите подкаст и проверьте список.
6. Отправьте невалидное видео с `durationSeconds: 0` – получите 400 с ошибкой поля.
7. Удалите все созданные материалы. Повторный GET каждого удаленного ресурса возвращает 404.

Для автоматического воспроизведения импортируйте [Postman-коллекцию](postman/media-portal.postman_collection.json) в Postman и запустите ее через Collection Runner. Коллекция содержит все CRUD-операции, рейтинг и запросы с ошибками, автоматически сохраняет созданные ID.

## Тестирование

Для локальной сборки и тестов требуются JDK 21 и Maven 3.9+. Для интеграционных тестов требуется запущенный Docker.

```bash
mvn test
mvn verify
```

`mvn test` выполняет модульные тесты на JUnit и Mockito. `mvn verify` дополнительно запускает интеграционные тесты через Maven Failsafe: Testcontainers поднимает отдельные PostgreSQL и Redis, применяются реальные миграции Flyway, запросы выполняются через MockMvc. Проверяются CRUD для всех типов, валидация, 404, обновление и удаление эпизодов, кеширование, сортировка рейтинга и наличие OpenAPI.

Для запуска приложения из IDE или Maven достаточно поднять инфраструктуру и запустить Spring Boot:

```bash
docker compose up -d postgres redis
mvn spring-boot:run
```

## Структура проекта

- `article/`, `video/`, `podcast/` – контроллеры, сервисы, JPA-репозитории, сущности и DTO каждого типа контента.
- `popularity/` – подсчет просмотров и REST API рейтинга.
- `common/` – единый формат ошибок и обработчик исключений.
- `config/` – конфигурация Redis-кеша и OpenAPI.
- `src/main/resources/db/migration/` – SQL-миграции Flyway.
- `src/test/` – модульные и интеграционные тесты.
- `postman/` – коллекция для демонстрации API.
