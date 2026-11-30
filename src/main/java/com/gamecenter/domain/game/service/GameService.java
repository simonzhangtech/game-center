package com.gamecenter.domain.game.service;

import com.gamecenter.domain.game.exception.GameNotFoundException;
import com.gamecenter.domain.game.model.Game;
import com.gamecenter.domain.game.model.GameListType;
import com.gamecenter.domain.game.model.GameStatus;
import com.gamecenter.domain.game.repository.GameRepository;

import java.time.Instant;
import java.util.List;

/** Domain operations for creating and retrieving game aggregates. */
public class GameService {

    private final GameRepository gameRepository;

    public GameService(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    public Game create(String name, String image, String description, Instant releaseAt,
                       GameStatus status, Instant publishedAt) {
        return gameRepository.save(Game.create(name, image, description, releaseAt, status, publishedAt));
    }

    public Game getById(Long id) {
        return gameRepository.getById(id)
                .orElseThrow(() -> new GameNotFoundException(id));
    }

    public List<Game> getList(GameListType type) {
        return gameRepository.getList(type);
    }
}
