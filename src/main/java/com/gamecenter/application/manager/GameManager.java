package com.gamecenter.application.manager;

import com.gamecenter.application.game.dto.GameListItemResult;
import com.gamecenter.application.game.dto.GameResult;
import com.gamecenter.domain.game.model.GameListType;
import com.gamecenter.domain.game.model.GameStatus;
import com.gamecenter.domain.game.service.GameService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Coordinates game use cases, transactions, and application result mapping. */
@Component
public class GameManager {

    private final GameService gameService;

    public GameManager(GameService gameService) {
        this.gameService = gameService;
    }

    @Transactional
    public GameResult create(String name, String image, String description, Instant releaseAt,
                             GameStatus status, Instant publishedAt) {
        return GameResult.from(gameService.create(name, image, description, releaseAt, status, publishedAt));
    }

    @Transactional(readOnly = true)
    public GameResult getById(Long id) {
        return GameResult.from(gameService.getById(id));
    }

    public List<GameListItemResult> getList(String name) {
        GameListType type = GameListType.fromName(name);
        return gameService.getList(type).stream().map(GameListItemResult::from).toList();
    }
}
