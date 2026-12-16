Бэкенд системы управления контентом для мультиформатного медиапортала. Выполнено в рамках работы по дисциплине "Специализированный Java".
___
REST API для статей, видео и подкастов, комментарии с вложенными ответами (MongoDB), статистика просмотров, рейтинг популярного контента и кеширование (Redis).

## Технологии

| Компонент | Технология |
|---|---|
| Язык | Java 21 (Eclipse Temurin) |
| Фреймворк | Spring Boot 3.5 (Spring Web, Spring Data JPA, Validation) |
| Основная СУБД | PostgreSQL 16 |
| Миграции | Flyway |
| Комментарии (доп. задание) | MongoDB 7 |
| Просмотры, рейтинг, кеш (доп. задание) | Redis 7 (Sorted Sets + `@Cacheable`) |
| Документация API | Swagger/OpenAPI (springdoc-openapi) |
| Тесты | JUnit 5, Mockito, Spring Boot Test, Testcontainers |
| Запуск | Docker, Docker Compose |

## Требования к окружению

Для запуска приложения (одной командой):

- Docker 20+ и Docker Compose v2 (`docker compose version`).

Для локальной разработки и запуска тестов:

- JDK 21 (Eclipse Temurin), Maven 3.9+ и работающий Docker (нужен для интеграционных тестов на Testcontainers).

## Быстрый запуск

```bash
docker compose up --build -d
```

Команда собирает образ приложения, поднимает PostgreSQL, MongoDB, Redis и запускает приложение. На пустой базе Flyway автоматически применит все миграции (`src/main/resources/db/migration`) и зальет демо-данные.

Логи приложения:

```bash
docker compose logs -f app
```

Адреса после запуска:

- Приложение (API): http://localhost:8080
- **Swagger UI:** http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## Запуск тестов

```bash
mvn test      # модульные тесты (сервисный слой, без Spring-контекста)
mvn verify    # модульные + интеграционные тесты (Testcontainers: PostgreSQL, MongoDB, Redis)
```

Стоит заметить, что интеграционные тесты автоматически пропускаются, если Docker недоступен.

## Демонстрационный сценарий

Выполните после `docker compose up --build -d`:

**1. Статьи (полный CRUD).**

```bash
# создать
curl -s -X POST localhost:8080/api/articles -H 'Content-Type: application/json' \
  -d '{"title":"Demo article","content":"Demo text","author":"Demo Author"}'
# прочитать
curl -s localhost:8080/api/articles/1
# обновить
curl -s -X PUT localhost:8080/api/articles/1 -H 'Content-Type: application/json' \
  -d '{"title":"Demo article v2","content":"Updated","author":"Demo Author"}'
# список
curl -s localhost:8080/api/articles
```

**2. Видеоролики.**

```bash
curl -s -X POST localhost:8080/api/videos -H 'Content-Type: application/json' \
  -d '{"title":"Demo video","url":"https://cdn.example.com/demo.mp4","durationSeconds":310}'
curl -s localhost:8080/api/videos/1
```

**3. Подкасты и эпизоды.**

```bash
curl -s -X POST localhost:8080/api/podcasts -H 'Content-Type: application/json' \
  -d '{"title":"DevTalk"}'
curl -s -X POST localhost:8080/api/podcasts/1/episodes -H 'Content-Type: application/json' \
  -d '{"episodeNumber":1,"title":"Pilot","audioUrl":"https://cdn.example.com/ep1.mp3","durationSeconds":600}'
curl -s localhost:8080/api/podcasts/1          # подкаст со списком эпизодов
# повторное добавление episodeNumber=1 вернет 409 Conflict
```

**4. Ошибки - единообразный формат ответа.**

```bash
curl -s localhost:8080/api/articles/99999
# {"timestamp":"...","status":404,"error":"Not Found","message":"Article with id 99999 not found",
#  "path":"/api/articles/99999","violations":[]}

curl -s -X POST localhost:8080/api/videos -H 'Content-Type: application/json' \
  -d '{"title":"Bad","url":"not-a-url","durationSeconds":-1}'
# 400 + список violations
```

**5. Комментарии (MongoDB): вложенные ответы и гибкая схема.**

```bash
# создать комментарий с произвольными метаданными
curl -s -X POST localhost:8080/api/content/article/1/comments -H 'Content-Type: application/json' \
  -d '{"author":"Alice","text":"Great!","metadata":{"source":"web","rating":5}}'
# ответ на комментарий (подставьте id из ответа выше)
curl -s -X POST localhost:8080/api/content/article/1/comments/<commentId>/replies \
  -H 'Content-Type: application/json' -d '{"author":"Bob","text":"Agree"}'
# дерево комментариев
curl -s localhost:8080/api/content/article/1/comments
```

**6. Просмотры и рейтинг (Redis Sorted Sets).**

```bash
curl -s -X POST localhost:8080/api/content/article/1/view    # повторите 2-3 раза
curl -s -X POST localhost:8080/api/content/video/1/view
# топ-10 материалов за текущий час
curl -s 'localhost:8080/api/content/popular?period=hour'
```

**7. Кеширование (Redis + `@Cacheable`).**

```bash
# сквозное чтение контента любого типа, результат кешируется
curl -s localhost:8080/api/content/article/1
# содержимое кеша Redis
docker compose exec redis redis-cli keys 'cms:*'
# cms:cache:content::ARTICLE:1  (кеш чтения), cms:popular:YYYYMMDDHH (рейтинг), cms:views:total (счетчик)

# PUT/DELETE инвалидируют кеш: после обновления GET вернет свежие данные
curl -s -X PUT localhost:8080/api/articles/1 -H 'Content-Type: application/json' \
  -d '{"title":"Fresh","content":"Text","author":"Author"}'
curl -s localhost:8080/api/content/article/1   # вернет "Fresh", а не устаревший кеш
```

**8. Swagger UI.** Откройте http://localhost:8080/swagger-ui.html - все эндпоинты доступны для интерактивных запросов.

Также все шаги сценария собраны в Postman-коллекции `postman/MediaCMS.postman_collection.json` (Postman -> Import -> File, затем задайте переменную `baseUrl`, по умолчанию `http://localhost:8080`).

## Обзор API

| Метод | Путь | Описание |
|---|---|---|
| POST | `/api/articles` | Создать статью (201) |
| GET | `/api/articles` | Список статей |
| GET | `/api/articles/{id}` | Статья по id |
| PUT | `/api/articles/{id}` | Обновить статью |
| DELETE | `/api/articles/{id}` | Удалить статью (204) |
| POST | `/api/videos` | Создать видео |
| GET | `/api/videos` / `/{id}` | Список / по id |
| PUT | `/api/videos/{id}` | Обновить видео |
| DELETE | `/api/videos/{id}` | Удалить видео |
| POST | `/api/podcasts` | Создать подкаст |
| GET | `/api/podcasts` / `/{id}` | Список / подкаст с эпизодами |
| PUT | `/api/podcasts/{id}` | Обновить подкаст |
| DELETE | `/api/podcasts/{id}` | Удалить подкаст (эпизоды удаляются каскадно) |
| POST | `/api/podcasts/{id}/episodes` | Добавить эпизод (дубликат номера -> 409) |
| PUT | `/api/podcasts/{id}/episodes/{episodeId}` | Обновить эпизод |
| DELETE | `/api/podcasts/{id}/episodes/{episodeId}` | Удалить эпизод |
| GET | `/api/content/{type}/{id}` | Сквозное чтение контента (`article|video|podcast`), кешируется в Redis |
| POST | `/api/content/{type}/{id}/view` | Зарегистрировать просмотр |
| GET | `/api/content/popular?period=hour` | Топ-10 популярного за час (Sorted Sets) |
| GET | `/api/content/{type}/{id}/comments` | Дерево комментариев (MongoDB) |
| POST | `/api/content/{type}/{id}/comments` | Создать комментарий |
| POST | `/api/content/{type}/{id}/comments/{commentId}/replies` | Вложенный ответ на комментарий |

Тип контента указывается без учета регистра: `article`, `video`, `podcast`.

## Архитектура и решения

```
src/main/java/com/example/mediacms/
├── MediaCmsApplication.java
├── config/        CacheConfig (Redis-кеш + @EnableCaching), OpenApiConfig
├── controller/    ArticleController, VideoController, PodcastController, ContentController
├── service/       бизнес-логика; внедрение зависимостей только через конструктор
├── repository/    Spring Data JPA-репозитории
├── entity/        Article, Video, Podcast, PodcastEpisode (JPA/Hibernate)
├── mongodb/       Comment (документ MongoDB), CommentRepository
├── dto/           request/response DTO с аннотациями валидации
├── content/       ContentType (enum типов контента)
└── exception/     NotFoundException, BadRequestException, ConflictException,
                   ApiError + GlobalExceptionHandler (единый формат ошибок)
```

- **Слои**: контроллеры не содержат бизнес-логики, репозитории не торчат в web-слой - между ними DTO и сервисы. Сущности JPA никогда не возвращаются клиенту напрямую.
- **Java 21 и Stream API**: обработка коллекций построена на Stream API (`map`, `filter`, `toList`, `IntStream`), DTO - `record`, switch-выражения с pattern matching используются в сервисах и обработчике ошибок.
- **Хранение (PostgreSQL + JPA + Flyway)**: структура БД создается только миграциями (`V1__content_schema.sql` - схема, `V2__seed_data.sql` - демо-данные), Hibernate работает в режиме `ddl-auto: validate`. Связь подкаст<->эпизоды - `@OneToMany`/`@ManyToOne` c `cascade = ALL`, `orphanRemoval = true` и `ON DELETE CASCADE` в БД.
- **Комментарии (MongoDB)**: каждый комментарий - документ в коллекции `comments` с полем `metadata` (произвольные поля - гибкая схема) и вложенными ответами `replies` (вложенные документы). Дерево комментариев отдается целиком одним запросом. Ссылка на контент - по типу (`ARTICLE/VIDEO/PODCAST`) и числовому id из PostgreSQL; при создании проверяется существование контента.
- **Рейтинг (Redis)**: просмотры инкрементируются в часовых бакетах `cms:popular:yyyyMMddHH` (Sorted Set: member=`<TYPE>:<id>`, score=число просмотров), топ-10 - `ZREVRANGE` по текущему часу; ключи живут 2 часа (TTL). Суммарные просмотры - hash `cms:views:total`.
- **Кеш (Redis)**: `GET /api/content/{type}/{id}` кешируется через `@Cacheable` (кеш `content`, TTL 10 минут, JSON-сериализация с информацией о типах). `@CacheEvict` в сервисах статей/видео/подкастов (включая операции с эпизодами) инвалидирует кеш при обновлении и удалении.
- **Ошибки**: `GlobalExceptionHandler` возвращает единый JSON `ApiError` (timestamp, status, error, message, path, violations) для 400 (валидация, некорректный JSON), 404, 409 (нарушение целостности, дубликат эпизода) и 500.
