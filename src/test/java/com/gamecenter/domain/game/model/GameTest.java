package com.gamecenter.domain.game.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameTest {

    @Test
    void createsUnsavedGameWithNormalizedName() {
        Game game = Game.create("  Game Center  ");
        assertEquals("Game Center", game.name());
        assertNull(game.id());
        assertNotNull(game.createdAt());
    }

    @Test
    void rejectsMissingName() {
        assertThrows(IllegalArgumentException.class, () -> Game.create(null));
        assertThrows(IllegalArgumentException.class, () -> Game.create(" \t "));
    }

    @Test
    void rejectsNameLongerThanOneHundredCharacters() {
        assertThrows(IllegalArgumentException.class, () -> Game.create("g".repeat(101)));
    }

    @Test
    void normalizesCatalogDetailsAndDefaultsToUnpublishedDraft() {
        Game game = Game.create("Example", "  https://example.com/game.png  ", "  Summary  ", null, null, null);
        assertEquals("https://example.com/game.png", game.image());
        assertEquals("Summary", game.description());
        assertNull(game.releaseAt());
        assertNull(game.publishedAt());
        assertEquals(GameStatus.DRAFT, game.status());
        assertEquals(0, game.popularity());
    }

    @Test
    void rejectsOversizedCatalogDetails() {
        assertThrows(IllegalArgumentException.class,
                () -> Game.create("Example", "x".repeat(2049), "Summary", null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> Game.create("Example", "image.png", "x".repeat(2001), null, null, null));
    }

    @Test
    void requiresReleaseTimesForUpcomingAndReleasedGames() {
        assertThrows(IllegalArgumentException.class,
                () -> Game.create("Example", null, null, null, GameStatus.UPCOMING, null));
        assertThrows(IllegalArgumentException.class,
                () -> Game.create("Example", null, null, null, GameStatus.RELEASED, null));
    }

    @Test
    void keepsPublicationReleaseAndCreationTimesIndependent() {
        Instant publication = Instant.parse("2026-01-01T00:00:00Z");
        Instant release = Instant.parse("2027-01-01T00:00:00Z");
        Game game = Game.create("Example", null, null, release, GameStatus.UPCOMING, publication);
        assertEquals(publication, game.publishedAt());
        assertEquals(release, game.releaseAt());
        assertNotNull(game.createdAt());
    }
}
