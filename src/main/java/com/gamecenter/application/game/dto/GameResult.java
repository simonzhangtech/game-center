package com.gamecenter.application.game.dto;

import com.gamecenter.domain.game.model.Game;

import java.time.Instant;

public record GameResult(Long id, String name, Instant createdAt) {

    public static GameResult from(Game game) {
        return new GameResult(game.id(), game.name(), game.createdAt());
    }
}
