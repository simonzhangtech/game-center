package com.gamecenter.infrastructure.persistence.game;

import com.gamecenter.application.game.dto.GameListItemResult;
import com.gamecenter.application.manager.GameManager;
import com.gamecenter.common.config.caffeine.CaffeineConfiguration;
import com.gamecenter.domain.game.exception.GameNotFoundException;
import com.gamecenter.domain.game.model.Game;
import com.gamecenter.domain.game.model.GameListType;
import com.gamecenter.domain.game.model.GameStatus;
import com.gamecenter.domain.game.repository.GameRepository;
import com.gamecenter.domain.game.service.GameService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.boot.cache.autoconfigure.CacheProperties;
import org.springframework.cache.annotation.AnnotationCacheOperationSource;
import org.springframework.cache.interceptor.CacheInterceptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Exercises repository cache annotations without an application context, database, Redis, or sleeps. */
class JpaGameRepositoryCacheTest {

    private static final Instant TIMESTAMP = Instant.parse("2026-01-01T00:00:00Z");
    private AtomicLong elapsedNanos;
    private StubDataRepository data;
    private GameRepository repository;
    private GameManager manager;

    @BeforeEach
    void setUp() {
        elapsedNanos = new AtomicLong();
        data = new StubDataRepository();
        var cacheManager = new CaffeineConfiguration().cacheManager(new CacheProperties(), elapsedNanos::get);
        CacheInterceptor interceptor = new CacheInterceptor();
        interceptor.setCacheManager(cacheManager);
        interceptor.setCacheOperationSources(new AnnotationCacheOperationSource());
        interceptor.afterPropertiesSet();
        interceptor.afterSingletonsInstantiated();

        ProxyFactory factory = new ProxyFactory(new JpaGameRepository(data.proxy()));
        factory.setInterfaces(GameRepository.class);
        factory.addAdvice(interceptor);
        repository = (GameRepository) factory.getProxy();
        manager = new GameManager(new GameService(repository));
    }

    @Test
    void cachesRepositoryResultsForEquivalentListNames() {
        setResult(GameListType.POPULAR, 1L, "Popular game");

        List<GameListItemResult> first = manager.getList(" popular ");
        assertThat(first).containsExactly(new GameListItemResult(1L, "Popular game", "image.png", "Summary"));
        assertThat(manager.getList("POPULAR")).isEqualTo(first);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(1);
    }

    @Test
    void keepsListCategoriesIndependent() {
        long id = 1;
        for (GameListType type : GameListType.values()) {
            setResult(type, id++, type.name());
        }
        for (int pass = 0; pass < 2; pass++) {
            id = 1;
            for (GameListType type : GameListType.values()) {
                assertThat(manager.getList(listName(type))).extracting(GameListItemResult::id).containsExactly(id++);
            }
        }
        for (GameListType type : GameListType.values()) {
            assertThat(data.queryCount(type)).isEqualTo(1);
        }
    }

    @Test
    void expiresAfterTenHoursWithoutExtendingLifetimeOnReads() {
        setResult(GameListType.POPULAR, 1L, "Original game");
        manager.getList("popular");
        setResult(GameListType.POPULAR, 2L, "Updated game");

        elapsedNanos.set(Duration.ofHours(9).toNanos());
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(1L);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(1);

        elapsedNanos.set(Duration.ofHours(10).toNanos());
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(2L);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(2);
    }

    @Test
    void cachesEmptyLists() {
        assertThat(manager.getList("recently")).isEmpty();
        assertThat(manager.getList("recently")).isEmpty();
        assertThat(data.queryCount(GameListType.RECENTLY)).isEqualTo(1);
    }

    @Test
    void propagatesQueryFailuresWithoutCachingThemAndCanRecover() {
        IllegalStateException failure = new IllegalStateException("Catalog is unavailable");
        data.queryFailure = failure;
        assertThatThrownBy(() -> manager.getList("popular")).isSameAs(failure);
        assertThatThrownBy(() -> manager.getList("popular")).isSameAs(failure);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(2);

        data.queryFailure = null;
        setResult(GameListType.POPULAR, 1L, "Recovered game");
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(1L);
        manager.getList("popular");
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(3);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "unknown"})
    void rejectsInvalidNamesBeforeCallingTheRepository(String name) {
        assertThatThrownBy(() -> manager.getList(name)).isInstanceOf(IllegalArgumentException.class);
        assertThat(data.queryCounts).isEmpty();
    }

    @Test
    void cachesIndividualGameLookups() {
        data.details.put(1L, GameEntity.from(game(1L, "Example game")));
        assertThat(manager.getById(1L).name()).isEqualTo("Example game");
        assertThat(manager.getById(1L).name()).isEqualTo("Example game");
        assertThat(data.lookupCount).isEqualTo(1);
    }

    @Test
    void doesNotCacheMissingGames() {
        assertThatThrownBy(() -> manager.getById(1L)).isInstanceOf(GameNotFoundException.class);
        assertThatThrownBy(() -> manager.getById(1L)).isInstanceOf(GameNotFoundException.class);
        assertThat(data.lookupCount).isEqualTo(2);

        data.details.put(1L, GameEntity.from(game(1L, "New game")));
        assertThat(manager.getById(1L).name()).isEqualTo("New game");
        manager.getById(1L);
        assertThat(data.lookupCount).isEqualTo(3);
    }

    @Test
    void evictsTheSavedGameDetails() {
        data.details.put(100L, GameEntity.from(game(100L, "Original game")));
        manager.getById(100L);
        repository.save(game(100L, "Updated game"));
        assertThat(manager.getById(100L).name()).isEqualTo("Updated game");
        assertThat(data.lookupCount).isEqualTo(2);
    }

    @Test
    void evictsListCachesAfterSuccessfulCommit() {
        setResult(GameListType.POPULAR, 1L, "Original game");
        manager.getList("popular");
        TransactionSynchronizationManager.initSynchronization();
        try {
            manager.create("Created game", null, null, TIMESTAMP, GameStatus.RELEASED, TIMESTAMP);
            setResult(GameListType.POPULAR, 2L, "New catalog");
            assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(1L);
            assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(1);
            TransactionSynchronizationUtils.triggerAfterCommit();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(2L);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(2);
    }

    @Test
    void keepsCachedResultsWhenSavingFails() {
        setResult(GameListType.POPULAR, 1L, "Original game");
        manager.getList("popular");
        IllegalStateException failure = new IllegalStateException("Write failed");
        data.saveFailure = failure;
        assertThatThrownBy(() -> manager.create("Created game", null, null, TIMESTAMP, GameStatus.RELEASED, TIMESTAMP))
                .isSameAs(failure);
        setResult(GameListType.POPULAR, 2L, "Other data");
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(1L);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(1);
    }

    @Test
    void keepsCachedResultsWhenTheTransactionRollsBack() {
        setResult(GameListType.POPULAR, 1L, "Original game");
        manager.getList("popular");
        TransactionSynchronizationManager.initSynchronization();
        try {
            manager.create("Created game", null, null, TIMESTAMP, GameStatus.RELEASED, TIMESTAMP);
            setResult(GameListType.POPULAR, 2L, "Other data");
            TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(1L);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(1);
    }

    @Test
    void doesNotCacheReadsFromRolledBackTransactions() {
        setResult(GameListType.POPULAR, 1L, "Uncommitted game");
        TransactionSynchronizationManager.initSynchronization();
        try {
            manager.getList("popular");
            TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        setResult(GameListType.POPULAR, 2L, "Committed game");
        assertThat(manager.getList("popular")).extracting(GameListItemResult::id).containsExactly(2L);
        assertThat(data.queryCount(GameListType.POPULAR)).isEqualTo(2);
    }

    private void setResult(GameListType type, long id, String name) {
        data.results.put(type, List.of(GameEntity.from(game(id, name))));
    }

    private static String listName(GameListType type) {
        return type == GameListType.MOST_ANTICIPATED ? "most-anticipated" : type.name().toLowerCase();
    }

    private static Game game(long id, String name) {
        return new Game(id, name, TIMESTAMP, "image.png", "Summary", TIMESTAMP, 0,
                GameStatus.RELEASED, TIMESTAMP);
    }

    private static class StubDataRepository implements InvocationHandler {

        private final Map<GameListType, List<GameEntity>> results = new EnumMap<>(GameListType.class);
        private final Map<GameListType, Integer> queryCounts = new EnumMap<>(GameListType.class);
        private final Map<Long, GameEntity> details = new HashMap<>();
        private int lookupCount;
        private RuntimeException queryFailure;
        private RuntimeException saveFailure;

        private SpringDataGameRepository proxy() {
            return (SpringDataGameRepository) Proxy.newProxyInstance(SpringDataGameRepository.class.getClassLoader(),
                    new Class<?>[]{SpringDataGameRepository.class}, this);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] arguments) {
            return switch (method.getName()) {
                case "getPopularList" -> getList(GameListType.POPULAR);
                case "getRecentlyList" -> getList(GameListType.RECENTLY);
                case "getUpcomingList" -> getList(GameListType.UPCOMING);
                case "getMostAnticipatedList" -> getList(GameListType.MOST_ANTICIPATED);
                case "findById" -> {
                    lookupCount++;
                    yield Optional.ofNullable(details.get((Long) arguments[0]));
                }
                case "save" -> {
                    if (saveFailure != null) {
                        throw saveFailure;
                    }
                    Game input = ((GameEntity) arguments[0]).toDomain();
                    Game saved = new Game(input.id() == null ? 100L : input.id(), input.name(), input.createdAt(),
                            input.image(), input.description(), input.releaseAt(), input.popularity(),
                            input.status(), input.publishedAt());
                    GameEntity entity = GameEntity.from(saved);
                    details.put(saved.id(), entity);
                    yield entity;
                }
                case "toString" -> "StubDataRepository";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == arguments[0];
                default -> throw new UnsupportedOperationException("Unexpected repository method: " + method.getName());
            };
        }

        private List<GameEntity> getList(GameListType type) {
            queryCounts.merge(type, 1, Integer::sum);
            if (queryFailure != null) {
                throw queryFailure;
            }
            return results.getOrDefault(type, List.of());
        }

        private int queryCount(GameListType type) {
            return queryCounts.getOrDefault(type, 0);
        }
    }
}
