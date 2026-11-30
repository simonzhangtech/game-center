package com.gamecenter.infrastructure.persistence.game;

import com.gamecenter.domain.game.model.Game;
import com.gamecenter.domain.game.model.GameStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "games")
public class GameEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 2048)
    private String image;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "release_at")
    private Instant releaseAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private GameStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(nullable = false)
    private long popularity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected GameEntity() {
    }

    public static GameEntity from(Game game) {
        GameEntity entity = new GameEntity();
        entity.id = game.id();
        entity.name = game.name();
        entity.image = game.image();
        entity.description = game.description();
        entity.releaseAt = game.releaseAt();
        entity.status = game.status();
        entity.publishedAt = game.publishedAt();
        entity.popularity = game.popularity();
        entity.createdAt = game.createdAt();
        return entity;
    }

    public Game toDomain() {
        return new Game(id, name, createdAt, image, description, releaseAt, popularity, status, publishedAt);
    }
}
