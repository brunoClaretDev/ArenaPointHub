package com.arenapointhub.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.arenapointhub.api.repository.AdministratorRepository;
import com.arenapointhub.api.service.AdministratorService;

/**
 * Cria o primeiro administrador a partir das variáveis de ambiente
 * ADMIN_USERNAME e ADMIN_PASSWORD. Não faz nada se elas não forem
 * informadas ou se o usuário já existir.
 */
@Component
public class AdministratorBootstrap implements ApplicationRunner {

    private final AdministratorRepository administratorRepository;
    private final AdministratorService administratorService;
    private final String username;
    private final String password;

    public AdministratorBootstrap(
            AdministratorRepository administratorRepository,
            AdministratorService administratorService,
            @Value("${app.admin.username:}") String username,
            @Value("${app.admin.password:}") String password) {
        this.administratorRepository = administratorRepository;
        this.administratorService = administratorService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() || password.isBlank()) {
            return;
        }

        if (!administratorRepository.existsByUsername(username.trim())) {
            administratorService.createAdministrator(username, password);
        }
    }
}