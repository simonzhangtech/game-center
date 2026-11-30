package com.gamecenter.interfaces.rest.game;

import com.gamecenter.application.manager.GameManager;
import com.gamecenter.interfaces.request.CreateGameRequest;
import com.gamecenter.interfaces.request.GetGameListRequest;
import com.gamecenter.interfaces.response.GameListItemResponse;
import com.gamecenter.interfaces.response.GameResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameManager gameManager;

    public GameController(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    @PostMapping
    public ResponseEntity<GameResponse> create(@Valid @RequestBody CreateGameRequest request) {
        GameResponse response = GameResponse.from(gameManager.create(
                request.name(), request.image(), request.description(), request.releaseAt(),
                request.status(), request.publishedAt()));
        return ResponseEntity.created(URI.create("/api/games/getById/" + response.id())).body(response);
    }

    @GetMapping("/getById/{id}")
    public GameResponse getById(@PathVariable Long id) {
        return GameResponse.from(gameManager.getById(id));
    }

    @GetMapping("/getList")
    public List<GameListItemResponse> getList(@Valid @ModelAttribute GetGameListRequest request) {
        return gameManager.getList(request.name()).stream().map(GameListItemResponse::from).toList();
    }

}
