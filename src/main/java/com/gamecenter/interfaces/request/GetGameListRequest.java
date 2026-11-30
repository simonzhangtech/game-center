package com.gamecenter.interfaces.request;

import jakarta.validation.constraints.NotBlank;

/** Query parameters for the unified game list endpoint. */
public record GetGameListRequest(
        @NotBlank(message = "List name must not be blank") String name) {
}
