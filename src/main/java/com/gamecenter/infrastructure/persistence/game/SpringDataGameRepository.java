package com.gamecenter.infrastructure.persistence.game;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SpringDataGameRepository extends JpaRepository<GameEntity, Long> {

    @Query(value = """
            SELECT g.* FROM games g
            WHERE g.status = :status
            ORDER BY g.popularity DESC, g.release_at DESC, g.id ASC
            LIMIT 10
            """, nativeQuery = true)
    List<GameEntity> getPopularList(@Param("status") String status);

    @Query(value = """
            SELECT g.* FROM games g
            WHERE g.status IN (:statuses)
            ORDER BY g.release_at DESC, g.id ASC
            LIMIT 10
            """, nativeQuery = true)
    List<GameEntity> getRecentlyList(@Param("statuses") List<String> statuses);

    @Query(value = """
            SELECT g.* FROM games g
            WHERE g.status = :status
            ORDER BY g.release_at DESC, g.id ASC
            LIMIT 10
            """, nativeQuery = true)
    List<GameEntity> getUpcomingList(@Param("status") String status);

    @Query(value = """
            SELECT g.* FROM games g
            WHERE g.status = :status
            ORDER BY g.popularity DESC, g.release_at DESC, g.id ASC
            LIMIT 10
            """, nativeQuery = true)
    List<GameEntity> getMostAnticipatedList(@Param("status") String status);
}
