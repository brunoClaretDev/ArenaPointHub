package com.arenapointhub.api.service;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.arenapointhub.api.dto.CategoryRequestDTO;
import com.arenapointhub.api.dto.CategoryResponseDTO;
import com.arenapointhub.api.dto.MatchResponseDTO;
import com.arenapointhub.api.dto.PlayerSummaryDTO;
import com.arenapointhub.api.exception.BusinessException;
import com.arenapointhub.api.model.Category;
import com.arenapointhub.api.model.Match;
import com.arenapointhub.api.model.Player;
import com.arenapointhub.api.model.Tournament;
import com.arenapointhub.api.model.enums.CategoryType;
import com.arenapointhub.api.repository.CategoryRepository;
import com.arenapointhub.api.repository.GroupRepository;
import com.arenapointhub.api.repository.MatchRepository;
import com.arenapointhub.api.repository.PlayerRepository;
import com.arenapointhub.api.repository.TournamentRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;
    private final BracketService bracketService;
    private final GroupRepository groupRepository;

    public CategoryService(
            CategoryRepository categoryRepository,
            TournamentRepository tournamentRepository,
            MatchRepository matchRepository,
            PlayerRepository playerRepository,
            GroupRepository groupRepository,
            BracketService bracketService) {

        this.categoryRepository = categoryRepository;
        this.tournamentRepository = tournamentRepository;
        this.matchRepository = matchRepository;
        this.playerRepository = playerRepository;
        this.groupRepository = groupRepository;
        this.bracketService = bracketService;
    }

    @Transactional
    public CategoryResponseDTO createCategory(
            CategoryRequestDTO dto,
            Long administratorId) {

        Tournament tournament = tournamentRepository
                .findByIdAndAdministrator_Id(
                        dto.getTournamentId(),
                        administratorId)
                .orElseThrow(() -> new BusinessException(
                        "Torneio não encontrado com o ID: " + dto.getTournamentId()));

        Category category = new Category();
        category.setTournament(tournament);

        copyDtoToEntity(dto, category);

        return mapToResponseDTO(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getAllCategories(Long administratorId) {

        return categoryRepository
                .findAllByTournament_Administrator_Id(administratorId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponseDTO getCategoryById(
            Long id,
            Long administratorId) {

        return mapToResponseDTO(
                findCategoryByAdministrator(id, administratorId));
    }

    @Transactional
    public CategoryResponseDTO updateCategory(
            Long id,
            CategoryRequestDTO dto,
            Long administratorId) {

        Category category = findCategoryByAdministrator(id, administratorId);

        Tournament tournament = tournamentRepository
                .findByIdAndAdministrator_Id(
                        dto.getTournamentId(),
                        administratorId)
                .orElseThrow(() -> new BusinessException(
                        "Torneio não encontrado com o ID: " + dto.getTournamentId()));

        category.setTournament(tournament);

        copyDtoToEntity(dto, category);

        return mapToResponseDTO(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id, Long administratorId) {

        Category category = findCategoryByAdministrator(
                id,
                administratorId);

        boolean hasMatches = matchRepository.existsByCategoryId(id);

        if (hasMatches) {
            throw new BusinessException(
                    "Não é possível excluir a categoria porque existem partidas vinculadas a ela.");
        }

        categoryRepository.delete(category);
    }

    private void copyDtoToEntity(
            CategoryRequestDTO dto,
            Category category) {

        category.setName(dto.getName());
        category.setType(dto.getType());
        category.setMinAge(dto.getMinAge());
        category.setMaxAge(dto.getMaxAge());
        category.setDescription(dto.getDescription());
        category.setScoringSystem(dto.getScoringSystem());
        category.setSetsToWinMatch(dto.getSetsToWinMatch());
    }

    private CategoryResponseDTO mapToResponseDTO(Category category) {

        CategoryResponseDTO dto = new CategoryResponseDTO();

        dto.setId(category.getId());
        dto.setName(category.getName());
        dto.setType(category.getType());
        dto.setMinAge(category.getMinAge());
        dto.setMaxAge(category.getMaxAge());
        dto.setDescription(category.getDescription());
        dto.setScoringSystem(category.getScoringSystem());
        dto.setSetsToWinMatch(category.getSetsToWinMatch());

        if (category.getTournament() != null) {
            dto.setTournamentId(category.getTournament().getId());
        }

        return dto;
    }

    @Transactional
    public void generatePlayoffs(Long categoryId, Long administratorId) {

        bracketService.generateKnockoutBracket(
                categoryId,
                administratorId);
    }

    @Transactional(readOnly = true)
    public List<MatchResponseDTO> getMatchesByCategory(
            Long categoryId,
            Long administratorId) {

        findCategoryByAdministrator(categoryId, administratorId);

        return matchRepository.findByCategoryId(categoryId)
                .stream()
                .map(this::mapMatchToResponseDTO)
                .toList();
    }

    private MatchResponseDTO mapMatchToResponseDTO(Match match) {

        MatchResponseDTO dto = new MatchResponseDTO();

        dto.setId(match.getId());

        if (match.getCategory() != null) {

            dto.setCategoryId(match.getCategory().getId());
            dto.setCategoryName(match.getCategory().getName());
        }

        if (match.getPlayer1() != null) {

            PlayerSummaryDTO p1 = new PlayerSummaryDTO();

            p1.setId(match.getPlayer1().getId());
            p1.setName(match.getPlayer1().getName());

            dto.setPlayer1(p1);
        }

        if (match.getPlayer2() != null) {

            PlayerSummaryDTO p2 = new PlayerSummaryDTO();

            p2.setId(match.getPlayer2().getId());
            p2.setName(match.getPlayer2().getName());

            dto.setPlayer2(p2);
        }

        dto.setTableOrCourt(match.getTableOrCourt());
        dto.setScheduledTime(match.getScheduledTime());
        dto.setScorePlayer1(match.getScorePlayer1());
        dto.setScorePlayer2(match.getScorePlayer2());
        dto.setStatus(match.getStatus());
        dto.setPhase(match.getPhase());

        return dto;
    }

    @Transactional(readOnly = true)
    public Player getChampionByCategoryId(
            Long categoryId,
            Long administratorId) {

        Category category = findCategoryByAdministrator(
                categoryId,
                administratorId);

        return category.getChampion();
    }

    public void validatePlayerAgeForCategory(
            Player player,
            Category category) {

        if (category.getType() == CategoryType.AGE) {

            if (player.getBirthDate() == null) {
                throw new BusinessException(
                        "A data de nascimento do jogador é obrigatória para categorias restritas por idade.");
            }

            int age = Period.between(
                    player.getBirthDate(),
                    LocalDate.now()).getYears();

            if (category.getMaxAge() != null
                    && age > category.getMaxAge()) {

                throw new BusinessException(
                        "O jogador tem " + age
                                + " anos e excede a idade máxima de "
                                + category.getMaxAge()
                                + " anos para a categoria "
                                + category.getName());
            }

            if (category.getMinAge() != null
                    && age < category.getMinAge()) {

                throw new BusinessException(
                        "O jogador tem " + age
                                + " anos e está abaixo da idade mínima de "
                                + category.getMinAge()
                                + " anos para a categoria "
                                + category.getName());
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Player> getPlayersByCategory(
            Long categoryId,
            Long administratorId) {

        Category category = findCategoryByAdministrator(
                categoryId,
                administratorId);

        return category.getPlayers();
    }
    
    @Transactional
    public void removePlayerFromCategory(
            Long categoryId,
            Long playerId,
            Long administratorId) {

        Category category = findCategoryByAdministrator(
                categoryId,
                administratorId);

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new BusinessException(
                        "Jogador não encontrado com o ID: " + playerId));

        boolean registered = category.getPlayers()
                .stream()
                .anyMatch(p -> p.getId().equals(player.getId()));

        if (!registered) {
            throw new BusinessException(
                    "O jogador não está inscrito na categoria.");
        }

        boolean belongsToGroup =
                groupRepository.existsByCategoryIdAndPlayersId(
                        categoryId,
                        playerId);

        if (belongsToGroup) {
            throw new BusinessException(
                    "Não é possível remover o jogador da categoria enquanto ele estiver vinculado a um grupo. Remova-o do grupo primeiro.");
        }

        boolean participatesInMatches = matchRepository
                .findByCategoryId(categoryId)
                .stream()
                .anyMatch(match ->
                        (match.getPlayer1() != null
                                && match.getPlayer1().getId().equals(playerId))
                        || (match.getPlayer2() != null
                                && match.getPlayer2().getId().equals(playerId)));

        if (participatesInMatches) {
            throw new BusinessException(
                    "Não é possível remover o jogador da categoria porque ele possui partidas vinculadas.");
        }

        category.getPlayers().removeIf(
                p -> p.getId().equals(player.getId()));

        categoryRepository.save(category);
    }
    
    @Transactional
    public void addPlayerToCategory(
            Long categoryId,
            Long playerId,
            Long administratorId) {

        Category category = findCategoryByAdministrator(
                categoryId,
                administratorId);

        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new BusinessException(
                        "Jogador não encontrado com o ID: " + playerId));

        validatePlayerAgeForCategory(player, category);

        boolean alreadyRegistered = category.getPlayers()
                .stream()
                .anyMatch(p -> p.getId().equals(player.getId()));

        if (alreadyRegistered) {
            throw new BusinessException(
                    "O jogador já está inscrito na categoria.");
        }

        category.getPlayers().add(player);

        categoryRepository.save(category);
    }
    
    @Transactional(readOnly = true)
    public List<Player> drawPlayersByCategory(
            Long categoryId,
            Long administratorId) {

        Category category = findCategoryByAdministrator(
                categoryId,
                administratorId);

        List<Player> players = new ArrayList<>(category.getPlayers());

        if (players.isEmpty()) {
            throw new BusinessException(
                    "Não existem jogadores inscritos na categoria.");
        }

        Collections.shuffle(players);

        return players;
    }
    
    private Category findCategoryByAdministrator(
            Long categoryId,
            Long administratorId) {

        return categoryRepository
                .findByIdAndTournament_Administrator_Id(
                        categoryId,
                        administratorId)
                .orElseThrow(() -> new BusinessException(
                        "Categoria não encontrada com o ID: " + categoryId));
    }
}