package com.gamecenter.infrastructure.persistence.game;

import com.gamecenter.domain.game.model.Game;
import com.gamecenter.domain.game.model.GameListType;
import com.gamecenter.domain.game.model.GameStatus;
import com.gamecenter.domain.game.repository.GameRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaGameRepository implements GameRepository {

    private final SpringDataGameRepository repository;

    public JpaGameRepository(SpringDataGameRepository repository) {
        this.repository = repository;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = "gameLists", allEntries = true),
            @CacheEvict(cacheNames = "games", key = "#result.id()")
    })
    public Game save(Game game) {
        return repository.save(GameEntity.from(game)).toDomain();
    }

    @Override
    @Cacheable(cacheNames = "games", key = "#p0", unless = "#result == null")
    public Optional<Game> getById(Long id) {
        return repository.findById(id).map(GameEntity::toDomain);
    }

    @Override
    @Cacheable(cacheNames = "gameLists", key = "#p0")
    public List<Game> getList(GameListType type) {
        List<GameEntity> games = switch (type) {
            case POPULAR -> repository.getPopularList(GameStatus.RELEASED.name());
            case RECENTLY -> repository.getRecentlyList(List.of(GameStatus.UPCOMING.name(), GameStatus.RELEASED.name()));
            case UPCOMING -> repository.getUpcomingList(GameStatus.UPCOMING.name());
            case MOST_ANTICIPATED -> repository.getMostAnticipatedList(GameStatus.UPCOMING.name());
        };
        return games.stream().map(GameEntity::toDomain).toList();
    }
}
