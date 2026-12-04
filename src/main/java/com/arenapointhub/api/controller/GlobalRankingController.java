
package com.arenapointhub.api.controller;

import com.arenapointhub.api.dto.GlobalRankingResponseDTO;
import com.arenapointhub.api.model.PlayerGlobalRanking;
import com.arenapointhub.api.repository.PlayerGlobalRankingRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rankings")
public class GlobalRankingController {

    private final PlayerGlobalRankingRepository rankingRepository;

    public GlobalRankingController(
            PlayerGlobalRankingRepository rankingRepository) {
        this.rankingRepository = rankingRepository;
    }

    @GetMapping("/year/{year}/category/{categoryId}")
    public ResponseEntity<List<GlobalRankingResponseDTO>>
            getGlobalRankingByYearAndCategory(
                    @PathVariable int year,
                    @PathVariable Long categoryId) {

        List<GlobalRankingResponseDTO> ranking = rankingRepository
                .findByCategoryIdAndYearOrderByTotalPointsDesc(
                        categoryId, year)
                .stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(ranking);
    }

    private GlobalRankingResponseDTO toResponseDTO(
            PlayerGlobalRanking ranking) {

        return new GlobalRankingResponseDTO(
                ranking.getId(),
                ranking.getPlayer().getId(),
                ranking.getPlayer().getName(),
                ranking.getPlayer().getClubAcademy(),
                ranking.getCategory().getId(),
                ranking.getCategory().getName(),
                ranking.getYear(),
                ranking.getTotalPoints(),
                ranking.getTournamentsPlayed()
        );
    }
}
