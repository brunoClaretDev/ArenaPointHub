package com.arenapointhub.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.arenapointhub.api.model.Player;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {

    boolean existsByEmail(String email);

    @Query("""
            SELECT p
            FROM Player p
            WHERE p.id = :playerId
              AND (
                    EXISTS (
                        SELECT c.id
                        FROM Category c
                        JOIN c.players registeredPlayer
                        WHERE registeredPlayer.id = p.id
                    )
                    OR EXISTS (
                        SELECT c.id
                        FROM Category c
                        WHERE c.champion.id = p.id
                    )
                    OR EXISTS (
                        SELECT g.id
                        FROM Group g
                        JOIN g.players groupPlayer
                        WHERE groupPlayer.id = p.id
                    )
                    OR EXISTS (
                        SELECT m.id
                        FROM Match m
                        WHERE m.player1.id = p.id
                           OR m.player2.id = p.id
                    )
                    OR EXISTS (
                        SELECT r.id
                        FROM PlayerGlobalRanking r
                        WHERE r.player.id = p.id
                    )
              )
            """)
    Optional<Player> findPlayerWithReferencesById(
            @Param("playerId") Long playerId);
}