INSERT INTO articles (title, content, author, published_at) VALUES
    ('Добро пожаловать в MediaCMS',
     'MediaCMS - бэкенд системы управления контентом для мультиформатного медиапортала. Через единый REST API поддерживаются статьи, видео и подкасты.',
     'Редакция портала', now() - interval '2 days'),
    ('Как мы масштабируем медиаплатформу',
     'В этой статье рассказывается, как платформа хранит контент в PostgreSQL, комментарии в MongoDB, а статистику просмотров - в Redis.',
     'Анна Иванова', now() - interval '1 day');

INSERT INTO videos (title, url, duration_seconds) VALUES
    ('Обзор платформы',
     'https://cdn.mediacms.example/videos/platform-overview.mp4', 310),
    ('Интервью с инженерной командой',
     'https://cdn.mediacms.example/videos/engineering-interview.mp4', 1275);

INSERT INTO podcasts (title) VALUES
    ('Разговоры о разработке');

INSERT INTO podcast_episodes (podcast_id, episode_number, title, audio_url, duration_seconds) VALUES
    (1, 1, 'Пилотный выпуск: зачем нужен MediaCMS',
     'https://cdn.mediacms.example/podcasts/episode-01.mp3', 2340),
    (1, 2, 'Обсуждение архитектуры: Java, Spring и контейнеры',
     'https://cdn.mediacms.example/podcasts/episode-02.mp3', 3120);
