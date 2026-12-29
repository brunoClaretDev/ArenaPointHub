
package com.arenapointhub.api.controller;

import com.arenapointhub.api.dto.TournamentScoringConfigDTO;
import com.arenapointhub.api.security.AdministratorPrincipal;
import com.arenapointhub.api.service.TournamentScoringConfigService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tournaments/scoring-config")
public class TournamentScoringConfigController {

    private final TournamentScoringConfigService configService;

    public TournamentScoringConfigController(
            TournamentScoringConfigService configService) {
        this.configService = configService;
    }

    @PostMapping
    public ResponseEntity<TournamentScoringConfigDTO> saveOrUpdateConfig(
            @Valid @RequestBody TournamentScoringConfigDTO dto,
            @AuthenticationPrincipal AdministratorPrincipal principal) {

        TournamentScoringConfigDTO savedConfig =
                configService.saveOrUpdateConfig(dto, principal.id());

        return ResponseEntity.ok(savedConfig);
    }

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<TournamentScoringConfigDTO> getConfigByTournament(
            @PathVariable Long tournamentId,
            @AuthenticationPrincipal AdministratorPrincipal principal) {

        TournamentScoringConfigDTO config =
                configService.getConfigByTournament(
                        tournamentId,
                        principal.id());

        return ResponseEntity.ok(config);
    }
}
