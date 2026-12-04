
package com.arenapointhub.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.arenapointhub.api.dto.GlobalRankingResponseDTO;
import com.arenapointhub.api.model.Category;
import com.arenapointhub.api.model.Player;
import com.arenapointhub.api.model.PlayerGlobalRanking;
import com.arenapointhub.api.repository.PlayerGlobalRankingRepository;

@ExtendWith(MockitoExtension.class)
class GlobalRankingControllerTest {

    private static final int TEST_YEAR = 2026;
    private static final Long TEST_CATEGORY_ID = 2L;

    @Mock
    private PlayerGlobalRankingRepository rankingRepository;

    private GlobalRankingController globalRankingController;

    @BeforeEach
    void setUp() {
        globalRankingController =
                new GlobalRankingController(rankingRepository);
    }

    @Test
    void shouldReturnGlobalRankingAsFlatResponseDTO() {
        Player player = new Player();
        player.setId(4L);
        player.setName("Jogador Teste 04");
        player.setClubAcademy("Academia Teste");

        Category category = new Category();
        category.setId(TEST_CATEGORY_ID);
        category.setName("Absoluto A");

        PlayerGlobalRanking ranking = new PlayerGlobalRanking(
                player, category, TEST_YEAR, 100, 1);
        ranking.setId(3L);

        when(rankingRepository
                .findByCategoryIdAndYearOrderByTotalPointsDesc(
                        TEST_CATEGORY_ID, TEST_YEAR))
                .thenReturn(List.of(ranking));

        ResponseEntity<List<GlobalRankingResponseDTO>> response =
                globalRankingController.getGlobalRankingByYearAndCategory(
                        TEST_YEAR, TEST_CATEGORY_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());

        GlobalRankingResponseDTO result = response.getBody().getFirst();

        assertEquals(3L, result.getId());
        assertEquals(4L, result.getPlayerId());
        assertEquals("Jogador Teste 04", result.getPlayerName());
        assertEquals("Academia Teste", result.getClubAcademy());
        assertEquals(TEST_CATEGORY_ID, result.getCategoryId());
        assertEquals("Absoluto A", result.getCategoryName());
        assertEquals(TEST_YEAR, result.getYear());
        assertEquals(100, result.getTotalPoints());
        assertEquals(1, result.getTournamentsPlayed());

        verify(rankingRepository)
                .findByCategoryIdAndYearOrderByTotalPointsDesc(
                        TEST_CATEGORY_ID, TEST_YEAR);
    }

    @Test
    void shouldReturnEmptyListWhenNoRankingExistsForYearAndCategory() {
        when(rankingRepository
                .findByCategoryIdAndYearOrderByTotalPointsDesc(
                        TEST_CATEGORY_ID, TEST_YEAR))
                .thenReturn(List.of());

        ResponseEntity<List<GlobalRankingResponseDTO>> response =
                globalRankingController.getGlobalRankingByYearAndCategory(
                        TEST_YEAR, TEST_CATEGORY_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(), response.getBody());

        verify(rankingRepository)
                .findByCategoryIdAndYearOrderByTotalPointsDesc(
                        TEST_CATEGORY_ID, TEST_YEAR);
    }
}
