package com.gamecenter.domain.game.model;

import java.time.Instant;
import java.util.Objects;

/** Game aggregate root. A null ID represents a new game awaiting database identity generation. */
public record Game(Long id, String name, Instant createdAt, String image, String description,
                   Instant releaseAt, long popularity, GameStatus status, Instant publishedAt) {

    public Game {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Game ID must be positive");
        }
        Objects.requireNonNull(createdAt, "Creation time must not be null");
        status = status == null ? GameStatus.DRAFT : status;
        if ((status == GameStatus.UPCOMING || status == GameStatus.RELEASED) && releaseAt == null) {
            throw new IllegalArgumentException("Upcoming and released games must have a release time");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Game name must not be blank");
        }
        name = name.strip();
        if (name.length() > 100) {
            throw new IllegalArgumentException("Game name must not exceed 100 characters");
        }
        image = image == null ? "" : image.strip();
        description = description == null ? "" : description.strip();
        if (image.length() > 2048) {
            throw new IllegalArgumentException("Game image must not exceed 2048 characters");
        }
        if (description.length() > 2000) {
            throw new IllegalArgumentException("Game description must not exceed 2000 characters");
        }
        if (popularity < 0) {
            throw new IllegalArgumentException("Game popularity must not be negative");
        }
    }

    public static Game create(String name) {
        return create(name, null, null, null, null, null);
    }

    public static Game create(String name, String image, String description, Instant releaseAt,
                              GameStatus status, Instant publishedAt) {
        Instant createdAt = Instant.now();
        return new Game(null, name, createdAt, image, description,
                releaseAt, 0, status, publishedAt);
    }
}
