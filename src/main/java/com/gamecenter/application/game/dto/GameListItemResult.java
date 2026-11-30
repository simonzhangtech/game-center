package com.gamecenter.application.game.dto;

import com.gamecenter.domain.game.model.Game;

public record GameListItemResult(Long id, String name, String image, String description) {

    public static GameListItemResult from(Game game) {
        return new GameListItemResult(game.id(), game.name(), game.image(), game.description());
    }
}
