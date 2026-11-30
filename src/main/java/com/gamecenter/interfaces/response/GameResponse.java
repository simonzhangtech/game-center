package com.gamecenter.interfaces.response;

import com.gamecenter.application.game.dto.GameResult;

import java.time.Instant;

/** HTTP response body for game creation and lookup. */
public record GameResponse(Long id, String name, Instant createdAt) {

    public static GameResponse from(GameResult result) {
        return new GameResponse(result.id(), result.name(), result.createdAt());
    }
}
