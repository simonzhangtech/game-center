package com.gamecenter.domain.game.model;

import java.util.Locale;

public enum GameListType {
    POPULAR,
    RECENTLY,
    UPCOMING,
    MOST_ANTICIPATED;

    public static GameListType fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("List name must not be blank");
        }
        return switch (name.strip().toLowerCase(Locale.ROOT)) {
            case "popular" -> POPULAR;
            case "recently" -> RECENTLY;
            case "upcoming" -> UPCOMING;
            case "most-anticipated" -> MOST_ANTICIPATED;
            default -> throw new IllegalArgumentException(
                    "Unsupported list name. Use popular, recently, upcoming, or most-anticipated");
        };
    }
}
