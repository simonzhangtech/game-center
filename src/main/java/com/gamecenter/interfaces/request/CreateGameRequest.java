package com.gamecenter.interfaces.request;

import com.gamecenter.domain.game.model.GameStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateGameRequest(
        @NotBlank(message = "Game name must not be blank")
        @Size(max = 100, message = "Game name must not exceed 100 characters")
        String name,
        @Size(max = 2048, message = "Game image must not exceed 2048 characters")
        String image,
        @Size(max = 2000, message = "Game description must not exceed 2000 characters")
        String description,
        Instant releaseAt,
        GameStatus status,
        Instant publishedAt) {
}
