package com.gamecenter.infrastructure.config;

import com.gamecenter.domain.game.repository.GameRepository;
import com.gamecenter.domain.game.service.GameService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers domain services without introducing Spring dependencies into the domain layer. */
@Configuration(proxyBeanMethods = false)
public class DomainServiceConfiguration {

    @Bean
    public GameService gameService(GameRepository gameRepository) {
        return new GameService(gameRepository);
    }
}
