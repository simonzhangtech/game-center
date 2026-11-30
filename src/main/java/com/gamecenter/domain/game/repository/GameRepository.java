package com.gamecenter.domain.game.repository;

import com.gamecenter.domain.game.model.Game;
import com.gamecenter.domain.game.model.GameListType;

import java.util.List;
import java.util.Optional;

/** Repository contract defined by the domain and implemented by infrastructure. */
public interface GameRepository {

    Game save(Game game);

    Optional<Game> getById(Long id);

    List<Game> getList(GameListType type);
}
