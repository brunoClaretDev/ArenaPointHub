
package com.arenapointhub.api.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.arenapointhub.api.dto.MatchRequestDTO;
import com.arenapointhub.api.dto.MatchResponseDTO;
import com.arenapointhub.api.dto.MatchScoreRequestDTO;
import com.arenapointhub.api.dto.MatchScoreUpdateDTO;
import com.arenapointhub.api.dto.MatchSetDTO;
import com.arenapointhub.api.dto.MatchWoRequestDTO;
import com.arenapointhub.api.dto.PlayerSummaryDTO;
import com.arenapointhub.api.exception.BusinessException;
import com.arenapointhub.api.model.Category;
import com.arenapointhub.api.model.Group;
import com.arenapointhub.api.model.Match;
import com.arenapointhub.api.model.MatchSet;
import com.arenapointhub.api.model.Player;
import com.arenapointhub.api.model.Tournament;
import com.arenapointhub.api.model.enums.MatchPhase;
import com.arenapointhub.api.model.enums.MatchStatus;
import com.arenapointhub.api.repository.CategoryRepository;
import com.arenapointhub.api.repository.GroupRepository;
import com.arenapointhub.api.repository.MatchRepository;
import com.arenapointhub.api.repository.MatchSetRepository;
import com.arenapointhub.api.repository.PlayerRepository;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final CategoryRepository categoryRepository;
    private final PlayerRepository playerRepository;
    private final MatchSetRepository matchSetRepository;
    private final GroupRepository groupRepository;
    private final GlobalRankingService globalRankingService;

    public MatchService(
            MatchRepository matchRepository,
            CategoryRepository categoryRepository,
            PlayerRepository playerRepository,
            MatchSetRepository matchSetRepository,
            GroupRepository groupRepository,
            GlobalRankingService globalRankingService) {

        this.matchRepository = matchRepository;
        this.categoryRepository = categoryRepository;
        this.playerRepository = playerRepository;
        this.matchSetRepository = matchSetRepository;
        this.groupRepository = groupRepository;
        this.globalRankingService = globalRankingService;
    }

    @Transactional
    public MatchResponseDTO createMatch(
            MatchRequestDTO dto,
            Long administratorId) {
    	
    	if (dto == null) {
    	    throw new BusinessException(
    	            "Os dados da partida são obrigatórios.");
    	}
    	
    	if (dto.getCategoryId() == null
    	        || dto.getPlayer1Id() == null
    	        || dto.getPlayer2Id() == null) {
    	    throw new BusinessException(
    	            "Categoria e os dois jogadores são obrigatórios.");
    	}
    	
    	if (dto.getStatus() != null
    	        && dto.getStatus() != MatchStatus.SCHEDULED) {
    	    throw new BusinessException(
    	            "Uma nova partida deve ser criada com o status SCHEDULED.");
    	}
    	
    	if ((dto.getScorePlayer1() != null && dto.getScorePlayer1() < 0)
    	        || (dto.getScorePlayer2() != null && dto.getScorePlayer2() < 0)) {
    	    throw new BusinessException(
    	            "Os placares não podem ser negativos.");
    	}

        if (dto.getPlayer1Id().equals(dto.getPlayer2Id())) {
            throw new BusinessException(
                    "Um jogador não pode jogar contra ele mesmo.");
        }

        Category category = categoryRepository
                .findByIdAndTournament_Administrator_Id(
                        dto.getCategoryId(),
                        administratorId)
                .orElseThrow(() -> new BusinessException(
                        "Categoria não encontrada: " + dto.getCategoryId()));

        boolean courtOccupied =
                matchRepository.existsByTableOrCourtAndScheduledTimeAndStatusNot(
                        dto.getTableOrCourt(),
                        dto.getScheduledTime(),
                        MatchStatus.CANCELED);

        if (courtOccupied) {
            throw new BusinessException(
                    "A mesa/quadra '" + dto.getTableOrCourt()
                    + "' já está ocupada no horário "
                    + dto.getScheduledTime());
        }

        boolean playersBusy = matchRepository.existsByPlayerBusy(
                dto.getPlayer1Id(),
                dto.getPlayer2Id(),
                dto.getScheduledTime(),
                MatchStatus.CANCELED);

        if (playersBusy) {
            throw new BusinessException(
                    "Um dos jogadores já possui partida agendada no horário "
                    + dto.getScheduledTime());
        }

        Player player1 = playerRepository.findById(dto.getPlayer1Id())
                .orElseThrow(() -> new BusinessException(
                        "Jogador 1 não encontrado: " + dto.getPlayer1Id()));

        Player player2 = playerRepository.findById(dto.getPlayer2Id())
                .orElseThrow(() -> new BusinessException(
                        "Jogador 2 não encontrado: " + dto.getPlayer2Id()));
        
        boolean player1Registered = category.getPlayers() != null
                && category.getPlayers().stream()
                        .anyMatch(registeredPlayer ->
                                registeredPlayer.getId().equals(player1.getId()));

        boolean player2Registered = category.getPlayers() != null
                && category.getPlayers().stream()
                        .anyMatch(registeredPlayer ->
                                registeredPlayer.getId().equals(player2.getId()));

        if (!player1Registered || !player2Registered) {
            throw new BusinessException(
                    "Os jogadores da partida devem estar inscritos na categoria informada.");
        }

        Match match = new Match();

        match.setCategory(category);
        match.setPlayer1(player1);
        match.setPlayer2(player2);
        match.setTableOrCourt(dto.getTableOrCourt());
        match.setScheduledTime(dto.getScheduledTime());

        match.setStatus(
                dto.getStatus() != null
                        ? dto.getStatus()
                        : MatchStatus.SCHEDULED);

        match.setScorePlayer1(
                dto.getScorePlayer1() != null
                        ? dto.getScorePlayer1()
                        : 0);

        match.setScorePlayer2(
                dto.getScorePlayer2() != null
                        ? dto.getScorePlayer2()
                        : 0);

        if (dto.getGroupId() != null) {

            Group group = groupRepository
                    .findByIdAndCategory_Tournament_Administrator_Id(
                            dto.getGroupId(),
                            administratorId)
                    .orElseThrow(() -> new BusinessException(
                            "Grupo não encontrado: " + dto.getGroupId()));

            if (!group.getCategory().getId().equals(category.getId())) {
                throw new BusinessException(
                        "O grupo informado não pertence à categoria selecionada.");
            }

            boolean player1BelongsToGroup = group.getPlayers() != null
                    && group.getPlayers().stream()
                            .anyMatch(groupPlayer ->
                                    groupPlayer.getId().equals(player1.getId()));

            boolean player2BelongsToGroup = group.getPlayers() != null
                    && group.getPlayers().stream()
                            .anyMatch(groupPlayer ->
                                    groupPlayer.getId().equals(player2.getId()));

            if (!player1BelongsToGroup || !player2BelongsToGroup) {
                throw new BusinessException(
                        "Os jogadores da partida devem pertencer ao grupo informado.");
            }

            match.setGroup(group);
        }

        Match savedMatch = matchRepository.save(match);

        return mapToResponseDTO(savedMatch);
    }

    @Transactional(readOnly = true)
    public List<MatchResponseDTO> getAllMatches(Long administratorId) {
        return matchRepository
                .findByCategory_Tournament_Administrator_Id(administratorId)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MatchResponseDTO> getMatchesByCategory(
            Long categoryId,
            Long administratorId) {

        if (!categoryRepository.existsByIdAndTournament_Administrator_Id(
                categoryId,
                administratorId)) {
            throw new BusinessException(
                    "Categoria não encontrada: " + categoryId);
        }

        return matchRepository
                .findByCategoryIdAndCategory_Tournament_Administrator_Id(
                        categoryId,
                        administratorId)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public MatchResponseDTO updateScore(
            Long matchId,
            MatchScoreUpdateDTO dto,
            Long administratorId) {

        if (dto == null) {
            throw new BusinessException(
                    "Os dados do placar são obrigatórios.");
        }

        Match match = findMatch(matchId, administratorId);

        ensureMatchCanBeEdited(match);

        Integer scorePlayer1 = dto.getScorePlayer1();
        Integer scorePlayer2 = dto.getScorePlayer2();

        if (scorePlayer1 == null || scorePlayer2 == null) {
            throw new BusinessException(
                    "Os placares dos dois jogadores são obrigatórios.");
        }

        if (scorePlayer1 < 0 || scorePlayer2 < 0) {
            throw new BusinessException(
                    "Os placares não podem ser negativos.");
        }

        MatchStatus requestedStatus;

        if (dto.getStatus() != null) {
            requestedStatus = dto.getStatus();
        } else if (match.getStatus() == MatchStatus.SCHEDULED) {
            requestedStatus = MatchStatus.IN_PROGRESS;
        } else {
            requestedStatus = match.getStatus();
        }

        ensureWalkoverUsesDedicatedFlow(requestedStatus);

        ensureValidStatusTransition(
                match.getStatus(),
                requestedStatus);

        if (requestedStatus == MatchStatus.FINISHED) {
            validateFinishedScore(match, scorePlayer1, scorePlayer2);
        }

        match.setScorePlayer1(scorePlayer1);
        match.setScorePlayer2(scorePlayer2);
        match.setStatus(requestedStatus);

        Match updatedMatch = matchRepository.save(match);

        if (updatedMatch.getStatus() == MatchStatus.FINISHED) {
            updateCategoryChampionIfFinalMatch(updatedMatch);
            advanceWinnerToNextRound(updatedMatch);
            checkAndDistributePointsIfFinalFinished(updatedMatch);
        }

        return mapToResponseDTO(updatedMatch);
    }

    @Transactional(readOnly = true)
    public List<MatchResponseDTO> getMatchesByStatus(
            MatchStatus status,
            Long administratorId) {

        return matchRepository
                .findByStatusAndCategory_Tournament_Administrator_Id(
                        status,
                        administratorId)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MatchResponseDTO> getMatchesByPlayer(
            Long playerId,
            Long administratorId) {

        return matchRepository
                .findByPlayerIdAndAdministratorId(
                        playerId,
                        administratorId)
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    private MatchResponseDTO mapToResponseDTO(Match entity) {
        MatchResponseDTO dto = new MatchResponseDTO();

        dto.setId(entity.getId());
        dto.setCategoryId(entity.getCategory().getId());
        dto.setCategoryName(entity.getCategory().getName());

        if (entity.getPlayer1() != null) {
            dto.setPlayer1(new PlayerSummaryDTO(
                    entity.getPlayer1().getId(),
                    entity.getPlayer1().getName(),
                    entity.getPlayer1().getClubAcademy()));
        }

        if (entity.getPlayer2() != null) {
            dto.setPlayer2(new PlayerSummaryDTO(
                    entity.getPlayer2().getId(),
                    entity.getPlayer2().getName(),
                    entity.getPlayer2().getClubAcademy()));
        }

        dto.setTableOrCourt(entity.getTableOrCourt());
        dto.setScheduledTime(entity.getScheduledTime());
        dto.setScorePlayer1(entity.getScorePlayer1());
        dto.setScorePlayer2(entity.getScorePlayer2());
        dto.setStatus(entity.getStatus());
        dto.setPhase(entity.getPhase());
        dto.setVersion(entity.getVersion());

        return dto;
    }

    @Transactional(readOnly = true)
    public MatchResponseDTO getMatchById(
            Long id,
            Long administratorId) {

        return mapToResponseDTO(findMatch(id, administratorId));
    }

    @Transactional
    public MatchResponseDTO updateMatch(
            Long id,
            MatchRequestDTO dto,
            Long administratorId) {

        if (dto == null) {
            throw new BusinessException(
                    "Os dados da partida são obrigatórios.");
        }

        Match match = findMatch(id, administratorId);

        ensureMatchCanBeEdited(match);
        ensureWalkoverUsesDedicatedFlow(dto.getStatus());

        if (dto.getStatus() != null) {
            ensureValidStatusTransition(
                    match.getStatus(),
                    dto.getStatus());
        }

        String tableOrCourt = dto.getTableOrCourt() != null
                ? dto.getTableOrCourt()
                : match.getTableOrCourt();

        String scheduledTime = dto.getScheduledTime() != null
                ? dto.getScheduledTime()
                : match.getScheduledTime();

        boolean scheduleWasUpdated = dto.getTableOrCourt() != null
                || dto.getScheduledTime() != null;

        if (scheduleWasUpdated
                && tableOrCourt != null
                && scheduledTime != null) {

            boolean courtOccupied = matchRepository
                    .existsByTableOrCourtAndScheduledTimeAndStatusNotExcludingMatch(
                            id,
                            tableOrCourt,
                            scheduledTime,
                            MatchStatus.CANCELED);

            if (courtOccupied) {
                throw new BusinessException(
                        "A mesa/quadra '" + tableOrCourt
                        + "' já está ocupada no horário "
                        + scheduledTime);
            }

            boolean playersBusy = matchRepository
                    .existsByPlayerBusyExcludingMatch(
                            id,
                            match.getPlayer1() != null
                            ? match.getPlayer1().getId() : null,
                    match.getPlayer2() != null
                            ? match.getPlayer2().getId() : null,
                            scheduledTime,
                            MatchStatus.CANCELED);

            if (playersBusy) {
                throw new BusinessException(
                        "Um dos jogadores já possui partida agendada no horário "
                        + scheduledTime);
            }
        }

        if (dto.getTableOrCourt() != null) {
            match.setTableOrCourt(dto.getTableOrCourt());
        }

        if (dto.getScheduledTime() != null) {
            match.setScheduledTime(dto.getScheduledTime());
        }

        boolean scoreWasUpdated = dto.getScorePlayer1() != null
                || dto.getScorePlayer2() != null;

        if (dto.getScorePlayer1() != null) {
            match.setScorePlayer1(dto.getScorePlayer1());
        }

        if (dto.getScorePlayer2() != null) {
            match.setScorePlayer2(dto.getScorePlayer2());
        }

        if (dto.getStatus() != null) {
            match.setStatus(dto.getStatus());
        } else if (scoreWasUpdated
                && match.getStatus() == MatchStatus.SCHEDULED) {
            match.setStatus(MatchStatus.IN_PROGRESS);
        }

        if (match.getScorePlayer1() < 0
                || match.getScorePlayer2() < 0) {
            throw new BusinessException(
                    "Os placares não podem ser negativos.");
        }

        if (match.getStatus() == MatchStatus.FINISHED) {
            validateFinishedScore(
                    match,
                    match.getScorePlayer1(),
                    match.getScorePlayer2());
        }

        Match updatedMatch = matchRepository.save(match);

        if (updatedMatch.getStatus() == MatchStatus.FINISHED) {
            updateCategoryChampionIfFinalMatch(updatedMatch);
            advanceWinnerToNextRound(updatedMatch);
            checkAndDistributePointsIfFinalFinished(updatedMatch);
        }

        return mapToResponseDTO(updatedMatch);
    }

    @Transactional
    public void saveMatchSets(
            Long matchId,
            MatchScoreRequestDTO dto,
            Long administratorId) {

        Match match = findMatch(matchId, administratorId);
        ensureMatchCanBeEdited(match);

        validateRequestedSets(match, dto);

        for (MatchSetDTO setDto : dto.getSets()) {
            int p1Score = setDto.getScorePlayer1();
            int p2Score = setDto.getScorePlayer2();

            boolean isP1WinnerSet = false;
            boolean isP2WinnerSet = false;

            if ((p1Score == 11 && p2Score <= 9)
                    || (p2Score == 11 && p1Score <= 9)) {

                if (p1Score == 11) {
                    isP1WinnerSet = true;
                } else {
                    isP2WinnerSet = true;
                }

            } else if (p1Score >= 10 && p2Score >= 10) {
                int diff = Math.abs(p1Score - p2Score);

                if (diff == 2) {
                    if (p1Score > p2Score) {
                        isP1WinnerSet = true;
                    } else {
                        isP2WinnerSet = true;
                    }
                }
            }

            if (!isP1WinnerSet && !isP2WinnerSet) {
                throw new BusinessException(
                        "Placar inválido para o set " + setDto.getSetNumber()
                        + ": O set deve terminar em 11 (com no máximo 9 para o perdedor) "
                        + "ou com 2 pontos de diferença a partir de 10x10 "
                        + "(ex: 12x10, 13x11).");
            }

            MatchSet matchSet = matchSetRepository
                    .findByMatchIdAndSetNumber(
                            matchId,
                            setDto.getSetNumber())
                    .orElse(new MatchSet());

            matchSet.setMatch(match);
            matchSet.setSetNumber(setDto.getSetNumber());
            matchSet.setScorePlayer1(p1Score);
            matchSet.setScorePlayer2(p2Score);

            matchSetRepository.save(matchSet);
        }

        List<MatchSet> allSets = new ArrayList<>(
                matchSetRepository.findByMatchId(matchId));

        if (allSets.stream().anyMatch(set -> set.getSetNumber() == null)) {
            throw new BusinessException(
                    "O número de todos os sets deve ser informado.");
        }

        allSets.sort(Comparator.comparing(MatchSet::getSetNumber));

        int setsWonPlayer1 = 0;
        int setsWonPlayer2 = 0;
        int expectedSetNumber = 1;
        int setsNeededToWin = determineSetsNeededToWin(match);

        for (MatchSet set : allSets) {
            if (set.getSetNumber() == null
                    || set.getSetNumber() != expectedSetNumber++) {
                throw new BusinessException(
                        "Os sets devem ser registrados em sequência, começando pelo set 1.");
            }

            if (setsWonPlayer1 >= setsNeededToWin
                    || setsWonPlayer2 >= setsNeededToWin) {
                throw new BusinessException(
                        "Não é permitido registrar sets após a partida já ter um vencedor.");
            }

            if (set.getScorePlayer1() > set.getScorePlayer2()) {
                setsWonPlayer1++;
            } else if (set.getScorePlayer2() > set.getScorePlayer1()) {
                setsWonPlayer2++;
            }
        }

        match.setScorePlayer1(setsWonPlayer1);
        match.setScorePlayer2(setsWonPlayer2);

        if (setsWonPlayer1 >= setsNeededToWin
                || setsWonPlayer2 >= setsNeededToWin) {

            match.setStatus(MatchStatus.FINISHED);

            Match savedMatch = matchRepository.save(match);

            updateCategoryChampionIfFinalMatch(savedMatch);
            advanceWinnerToNextRound(savedMatch);

            checkAndDistributePointsIfFinalFinished(savedMatch);

        } else {
            match.setStatus(MatchStatus.IN_PROGRESS);
            matchRepository.save(match);
        }
    }


	private void validateRequestedSets(
	        Match match,
	        MatchScoreRequestDTO dto) {
	
	    if (dto == null || dto.getSets() == null || dto.getSets().isEmpty()) {
	        throw new BusinessException(
	                "É necessário informar ao menos o resultado de um set.");
	    }
	
	    int maximumSetNumber = determineSetsNeededToWin(match) * 2 - 1;
	    Set<Integer> setNumbers = new HashSet<>();
	
	    for (MatchSetDTO setDto : dto.getSets()) {
	
	        if (setDto == null || setDto.getSetNumber() == null) {
	            throw new BusinessException(
	                    "Os dados do set são inválidos. Informe o número do set "
	                    + "e placares não negativos.");
	        }
	
	        if (setDto.getSetNumber() < 1
	                || setDto.getSetNumber() > maximumSetNumber) {
	            throw new BusinessException(
	                    "O número do set deve estar entre 1 e "
	                    + maximumSetNumber + ".");
	        }
	
	        if (setDto.getScorePlayer1() == null
	                || setDto.getScorePlayer2() == null
	                || setDto.getScorePlayer1() < 0
	                || setDto.getScorePlayer2() < 0) {
	            throw new BusinessException(
	                    "Os dados do set são inválidos. Informe o número do set "
	                    + "e placares não negativos.");
	        }
	
	        if (!setNumbers.add(setDto.getSetNumber())) {
	            throw new BusinessException(
	                    "O número do set " + setDto.getSetNumber()
	                    + " foi informado mais de uma vez.");
	        }
	    }
	}


    private void validateFinishedScore(
            Match match,
            Integer scorePlayer1,
            Integer scorePlayer2) {

        if (scorePlayer1 == null || scorePlayer2 == null) {
            throw new BusinessException(
                    "Os placares dos dois jogadores são obrigatórios.");
        }

        if (scorePlayer1 < 0 || scorePlayer2 < 0) {
            throw new BusinessException(
                    "Os placares não podem ser negativos.");
        }

        if (scorePlayer1.equals(scorePlayer2)) {
            throw new BusinessException(
                    "Uma partida não pode ser encerrada empatada.");
        }

        int setsNeededToWin = determineSetsNeededToWin(match);
        int winningScore = Math.max(scorePlayer1, scorePlayer2);
        int losingScore = Math.min(scorePlayer1, scorePlayer2);

        if (winningScore != setsNeededToWin
                || losingScore >= setsNeededToWin) {
            throw new BusinessException(
                    "Placar final inválido. O vencedor deve alcançar "
                            + setsNeededToWin
                            + " sets, e o adversário deve ter menos sets.");
        }
    }

    private void updateCategoryChampionIfFinalMatch(Match match) {
        if (match.getPhase() != MatchPhase.FINAL
                || (match.getStatus() != MatchStatus.FINISHED
                        && match.getStatus() != MatchStatus.WO)) {
            return;
        }

        Player champion = match.getScorePlayer1() > match.getScorePlayer2()
                ? match.getPlayer1()
                : match.getPlayer2();

        Category category = match.getCategory();
        category.setChampion(champion);
        categoryRepository.save(category);
    }

    private void ensureWalkoverUsesDedicatedFlow(MatchStatus requestedStatus) {
        if (requestedStatus == MatchStatus.WO) {
            throw new BusinessException(
                    "Registre o W.O. pelo fluxo específico de registro de W.O.");
        }
    }
    
    private void ensureValidStatusTransition(
            MatchStatus currentStatus,
            MatchStatus requestedStatus) {

        if (requestedStatus == null || currentStatus == requestedStatus) {
            return;
        }

        boolean isValidTransition = switch (currentStatus) {
            case SCHEDULED -> requestedStatus == MatchStatus.IN_PROGRESS
                    || requestedStatus == MatchStatus.FINISHED
                    || requestedStatus == MatchStatus.CANCELED;

            case IN_PROGRESS -> requestedStatus == MatchStatus.FINISHED
                    || requestedStatus == MatchStatus.CANCELED;

            case FINISHED, CANCELED, WO -> false;
        };

        if (!isValidTransition) {
            throw new BusinessException(
                    "Transição de status não permitida: "
                            + currentStatus + " para " + requestedStatus + ".");
        }
    }

    private void ensureMatchCanBeEdited(Match match) {
        if (match.getStatus() == MatchStatus.FINISHED
                || match.getStatus() == MatchStatus.WO) {
            throw new BusinessException(
                    "Não é permitido alterar uma partida encerrada.");
        }

        if (match.getStatus() == MatchStatus.CANCELED) {
            throw new BusinessException(
                    "Não é permitido alterar uma partida cancelada.");
        }
    }

    private int determineSetsNeededToWin(Match match) {
        if (match.getCategory() != null
                && match.getCategory().getSetsToWinMatch() > 0) {
            return match.getCategory().getSetsToWinMatch();
        }

        return 2;
    }

    @Transactional(readOnly = true)
    public List<MatchSetDTO> getSetsByMatchId(
            Long matchId,
            Long administratorId) {

        findMatch(matchId, administratorId);

        return matchSetRepository.findByMatchId(matchId)
                .stream()
                .map(set -> new MatchSetDTO(
                        set.getSetNumber(),
                        set.getScorePlayer1(),
                        set.getScorePlayer2()))
                .collect(Collectors.toList());
    }

    @Transactional
    public MatchResponseDTO registerWalkover(
            Long matchId,
            MatchWoRequestDTO dto,
            Long administratorId) {
    	
    	if (dto == null) {
    	    throw new BusinessException(
    	            "Os dados do W.O. são obrigatórios.");
    	}

        Match match = findMatch(matchId, administratorId);

        if (match.getStatus() != MatchStatus.SCHEDULED) {
            throw new BusinessException(
                    "Só é possível registrar WO em partidas agendadas.");
        }

        Long winnerId = dto.getWinnerPlayerId();

        if (winnerId == null) {
            throw new BusinessException(
                    "O jogador vencedor do W.O. deve ser informado.");
        }

        boolean isPlayer1Winner = match.getPlayer1() != null
                && winnerId.equals(match.getPlayer1().getId());

        boolean isPlayer2Winner = match.getPlayer2() != null
                && winnerId.equals(match.getPlayer2().getId());

        if (!isPlayer1Winner && !isPlayer2Winner) {
            throw new BusinessException(
                    "O jogador informado não faz parte desta partida.");
        }

        int setsNeededToWin = determineSetsNeededToWin(match);

        for (int setNumber = 1; setNumber <= setsNeededToWin; setNumber++) {
            MatchSet matchSet = matchSetRepository
                    .findByMatchIdAndSetNumber(matchId, setNumber)
                    .orElse(new MatchSet());

            matchSet.setMatch(match);
            matchSet.setSetNumber(setNumber);

            if (isPlayer1Winner) {
                matchSet.setScorePlayer1(11);
                matchSet.setScorePlayer2(0);
            } else {
                matchSet.setScorePlayer1(0);
                matchSet.setScorePlayer2(11);
            }

            matchSetRepository.save(matchSet);
        }

        match.setScorePlayer1(isPlayer1Winner ? setsNeededToWin : 0);
        match.setScorePlayer2(isPlayer2Winner ? setsNeededToWin : 0);
        match.setStatus(MatchStatus.WO);

        Match updatedMatch = matchRepository.save(match);

        updateCategoryChampionIfFinalMatch(updatedMatch);
        advanceWinnerToNextRound(updatedMatch);
        checkAndDistributePointsIfFinalFinished(updatedMatch);

        return mapToResponseDTO(updatedMatch);
    }

    private Match findMatch(Long matchId, Long administratorId) {
        return matchRepository
                .findByIdAndCategory_Tournament_Administrator_Id(
                        matchId,
                        administratorId)
                .orElseThrow(() -> new BusinessException(
                        "Partida não encontrada com ID: " + matchId));
    }

    private void checkAndDistributePointsIfFinalFinished(Match match) {
        if (match.getPhase() != MatchPhase.FINAL
                || (match.getStatus() != MatchStatus.FINISHED
                        && match.getStatus() != MatchStatus.WO)) {
            return;
        }

        Tournament tournament = match.getCategory().getTournament();

        if (tournament == null) {
            return;
        }

        Long administratorId = tournament.getAdministrator().getId();

        List<Match> allMatches = matchRepository
                .findByCategoryIdAndCategory_Tournament_Administrator_Id(
                        match.getCategory().getId(),
                        administratorId);

        globalRankingService.processTournamentCompletion(
                tournament,
                allMatches);
    }

    public void advanceWinnerToNextRound(Match finishedMatch) {
        if (finishedMatch.getPhase() == null
                || finishedMatch.getPhase() == MatchPhase.GROUP) {
            return;
        }

        Player winner;

        if (finishedMatch.getPlayer1() != null
                && finishedMatch.getPlayer2() == null) {
            winner = finishedMatch.getPlayer1();

        } else if (finishedMatch.getPlayer2() != null
                && finishedMatch.getPlayer1() == null) {
            winner = finishedMatch.getPlayer2();

        } else if (finishedMatch.getScorePlayer1()
                > finishedMatch.getScorePlayer2()) {
            winner = finishedMatch.getPlayer1();

        } else if (finishedMatch.getScorePlayer2()
                > finishedMatch.getScorePlayer1()) {
            winner = finishedMatch.getPlayer2();

        } else {
            return;
        }

        MatchPhase nextPhase = getNextPhase(finishedMatch.getPhase());

        if (nextPhase == null) {
            return;
        }

        Long categoryId = finishedMatch.getCategory().getId();
        Long administratorId = finishedMatch.getCategory()
                .getTournament()
                .getAdministrator()
                .getId();

        List<Match> categoryMatches = matchRepository
                .findByCategoryIdAndCategory_Tournament_Administrator_Id(
                        categoryId,
                        administratorId);

        List<Match> currentPhaseMatches = categoryMatches.stream()
                .filter(match -> match.getPhase() == finishedMatch.getPhase())
                .sorted(Comparator.comparing(Match::getId))
                .collect(Collectors.toList());

        List<Match> nextRoundMatches = categoryMatches.stream()
                .filter(match -> match.getPhase() == nextPhase)
                .sorted(Comparator.comparing(Match::getId))
                .collect(Collectors.toList());

        if (nextRoundMatches.isEmpty()) {
            throw new BusinessException(
                    "Não existe partida cadastrada para a próxima fase do mata-mata.");
        }

        int matchIndex = -1;

        for (int i = 0; i < currentPhaseMatches.size(); i++) {
            if (currentPhaseMatches.get(i).getId()
                    .equals(finishedMatch.getId())) {
                matchIndex = i;
                break;
            }
        }

        if (matchIndex == -1) {
            throw new BusinessException(
                    "A partida finalizada não foi encontrada na estrutura da fase atual do mata-mata.");
        }

        int targetMatchIndex = matchIndex / 2;

        if (targetMatchIndex >= nextRoundMatches.size()) {
            throw new BusinessException(
                    "Não foi encontrada a partida correspondente na próxima fase do mata-mata.");
        }

        Match targetMatch = nextRoundMatches.get(targetMatchIndex);

        boolean winnerAdvancesToPlayer1 = matchIndex % 2 == 0;

        Player targetPlayer = winnerAdvancesToPlayer1
                ? targetMatch.getPlayer1()
                : targetMatch.getPlayer2();

        Player oppositePlayer = winnerAdvancesToPlayer1
                ? targetMatch.getPlayer2()
                : targetMatch.getPlayer1();

        if (targetPlayer != null) {
            if (targetPlayer.getId().equals(winner.getId())) {
                return;
            }

            throw new BusinessException(
                    "A vaga do vencedor na próxima fase já está ocupada por outro jogador.");
        }

        if (oppositePlayer != null
                && oppositePlayer.getId().equals(winner.getId())) {
            throw new BusinessException(
                    "O vencedor já está posicionado no lado incorreto da próxima partida.");
        }

        if (winnerAdvancesToPlayer1) {
            targetMatch.setPlayer1(winner);
        } else {
            targetMatch.setPlayer2(winner);
        }

        matchRepository.save(targetMatch);
    }

    private MatchPhase getNextPhase(MatchPhase currentPhase) {
        switch (currentPhase) {
            case ROUND_OF_32:
                return MatchPhase.ROUND_OF_16;
            case ROUND_OF_16:
                return MatchPhase.QUARTER_FINAL;
            case QUARTER_FINAL:
                return MatchPhase.SEMI_FINAL;
            case SEMI_FINAL:
                return MatchPhase.FINAL;
            default:
                return null;
        }
    }
}
