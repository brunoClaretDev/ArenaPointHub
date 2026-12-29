package com.arenapointhub.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.arenapointhub.api.dto.TournamentScoringConfigDTO;
import com.arenapointhub.api.service.TournamentScoringConfigService;
import com.arenapointhub.api.security.AdministratorPrincipal;

@ExtendWith(MockitoExtension.class)
class TournamentScoringConfigControllerTest {

    @Mock
    private TournamentScoringConfigService configService;

    private TournamentScoringConfigController configController;

    private AdministratorPrincipal principal;

    @BeforeEach
    void setUp() {
        configController = new TournamentScoringConfigController(configService);

        principal = new AdministratorPrincipal(
                1L,
                "admin",
                "password",
                true);
    }
    @Test
    void shouldSaveOrUpdateConfig() {
        TournamentScoringConfigDTO request = new TournamentScoringConfigDTO();
        TournamentScoringConfigDTO expected = new TournamentScoringConfigDTO();

        when(configService.saveOrUpdateConfig(request, 1L))
        .thenReturn(expected);

        ResponseEntity<TournamentScoringConfigDTO> response =
                configController.saveOrUpdateConfig(request, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expected, response.getBody());

        verify(configService).saveOrUpdateConfig(request, 1L);
    }

    @Test
    void shouldGetConfigByTournament() {
        Long tournamentId = 1L;
        TournamentScoringConfigDTO expected =
                new TournamentScoringConfigDTO();

        when(configService.getConfigByTournament(tournamentId, 1L))
        	.thenReturn(expected);

        ResponseEntity<TournamentScoringConfigDTO> response =
                configController.getConfigByTournament(tournamentId, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expected, response.getBody());

        verify(configService).getConfigByTournament(tournamentId, 1L);
    }
}