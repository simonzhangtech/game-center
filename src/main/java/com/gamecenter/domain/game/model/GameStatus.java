package com.gamecenter.domain.game.model;

/** Editorial lifecycle state, independent of publication and release timestamps. */
public enum GameStatus {
    DRAFT,
    UPCOMING,
    RELEASED,
    ARCHIVED
}
