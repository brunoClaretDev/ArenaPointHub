
package com.arenapointhub.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.arenapointhub.api.model.TournamentScoringConfig;

@Repository
public interface TournamentScoringConfigRepository
        extends JpaRepository<TournamentScoringConfig, Long> {

    Optional<TournamentScoringConfig> findByTournamentId(Long tournamentId);

    Optional<TournamentScoringConfig> findByTournament_IdAndTournament_Administrator_Id(
            Long tournamentId,
            Long administratorId);
}
