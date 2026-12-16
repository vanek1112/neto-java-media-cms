CREATE TABLE articles (
    id           BIGSERIAL PRIMARY KEY,
    title        VARCHAR(255) NOT NULL,
    content      TEXT         NOT NULL,
    author       VARCHAR(255) NOT NULL,
    published_at TIMESTAMPTZ
);

CREATE TABLE videos (
    id               BIGSERIAL PRIMARY KEY,
    title            VARCHAR(255)  NOT NULL,
    url              VARCHAR(1024) NOT NULL,
    duration_seconds BIGINT        NOT NULL CHECK (duration_seconds > 0)
);

CREATE TABLE podcasts (
    id    BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL
);

CREATE TABLE podcast_episodes (
    id               BIGSERIAL PRIMARY KEY,
    podcast_id       BIGINT        NOT NULL REFERENCES podcasts (id) ON DELETE CASCADE,
    episode_number   INTEGER       NOT NULL,
    title            VARCHAR(255)  NOT NULL,
    audio_url        VARCHAR(1024) NOT NULL,
    duration_seconds BIGINT        NOT NULL CHECK (duration_seconds > 0),
    CONSTRAINT uq_podcast_episode_number UNIQUE (podcast_id, episode_number)
);

CREATE INDEX idx_podcast_episodes_podcast_id ON podcast_episodes (podcast_id);
