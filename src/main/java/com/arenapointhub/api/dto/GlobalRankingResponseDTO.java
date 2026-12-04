
package com.arenapointhub.api.dto;

public class GlobalRankingResponseDTO {

    private Long id;
    private Long playerId;
    private String playerName;
    private String clubAcademy;
    private Long categoryId;
    private String categoryName;
    private int year;
    private int totalPoints;
    private int tournamentsPlayed;

    public GlobalRankingResponseDTO() {
    }

    public GlobalRankingResponseDTO(
            Long id,
            Long playerId,
            String playerName,
            String clubAcademy,
            Long categoryId,
            String categoryName,
            int year,
            int totalPoints,
            int tournamentsPlayed) {
        this.id = id;
        this.playerId = playerId;
        this.playerName = playerName;
        this.clubAcademy = clubAcademy;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.year = year;
        this.totalPoints = totalPoints;
        this.tournamentsPlayed = tournamentsPlayed;
    }

    public Long getId() {
        return id;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getClubAcademy() {
        return clubAcademy;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public int getYear() {
        return year;
    }

    public int getTotalPoints() {
        return totalPoints;
    }

    public int getTournamentsPlayed() {
        return tournamentsPlayed;
    }
}
