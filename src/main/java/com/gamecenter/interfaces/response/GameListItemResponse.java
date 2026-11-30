package com.gamecenter.interfaces.response;

import com.gamecenter.application.game.dto.GameListItemResult;

/** Game summary returned by the public list endpoints. */
public record GameListItemResponse(Long id, String name, String image, String description) {

    public static GameListItemResponse from(GameListItemResult result) {
        return new GameListItemResponse(result.id(), result.name(), result.image(), result.description());
    }
}
