

-- Created on: 2026-11-30
-- Existing games remain released at their original creation time.
ALTER TABLE games ADD COLUMN image VARCHAR(2048) NOT NULL DEFAULT '';
ALTER TABLE games ADD COLUMN description VARCHAR(2000) NOT NULL DEFAULT '';
ALTER TABLE games ADD COLUMN release_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);
ALTER TABLE games ADD COLUMN popularity BIGINT NOT NULL DEFAULT 0;

UPDATE games SET release_at = created_at;

CREATE INDEX idx_games_release_at ON games (release_at, id);
CREATE INDEX idx_games_popularity ON games (popularity, release_at, id);
