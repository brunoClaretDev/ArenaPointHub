package com.arenapointhub.api.model;

import com.arenapointhub.api.model.enums.MatchPhase;
import com.arenapointhub.api.model.enums.MatchStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;
    
    @ManyToOne
    @JoinColumn(name = "group_id", nullable = true) // Pode ser nulo caso haja partidas fora de grupos
    private Group group;

    @ManyToOne
    @JoinColumn(name = "player1_id", nullable = true)
    private Player player1;

    @ManyToOne
    @JoinColumn(name = "player2_id", nullable = true)
    private Player player2;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchPhase phase = MatchPhase.GROUP; // Padrão continua sendo grupo para não quebrar o que já existe

    private String tableOrCourt;
    private String scheduledTime;
    
    private Integer scorePlayer1 = 0;
    private Integer scorePlayer2 = 0;

    @Enumerated(EnumType.STRING)
    private MatchStatus status = MatchStatus.SCHEDULED;

    public Match() {
    }

    public Match(Long id, Category category, Player player1, Player player2, String tableOrCourt, String scheduledTime, MatchStatus status) {
        this.id = id;
        this.category = category;
        this.player1 = player1;
        this.player2 = player2;
        this.tableOrCourt = tableOrCourt;
        this.scheduledTime = scheduledTime;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
    
    public Long getVersion() {
        return version;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }
    
    public Group getGroup() {
        return group;
    }

    public void setGroup(Group group) {
        this.group = group;
    }

    public Player getPlayer1() {
        return player1;
    }

    public void setPlayer1(Player player1) {
        this.player1 = player1;
    }

    public Player getPlayer2() {
        return player2;
    }

    public void setPlayer2(Player player2) {
        this.player2 = player2;
    }

    public String getTableOrCourt() {
        return tableOrCourt;
    }

    public void setTableOrCourt(String tableOrCourt) {
        this.tableOrCourt = tableOrCourt;
    }

    public String getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(String scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

    public Integer getScorePlayer1() {
        return scorePlayer1;
    }

    public void setScorePlayer1(Integer scorePlayer1) {
        this.scorePlayer1 = scorePlayer1;
    }

    public Integer getScorePlayer2() {
        return scorePlayer2;
    }

    public void setScorePlayer2(Integer scorePlayer2) {
        this.scorePlayer2 = scorePlayer2;
    }

    public MatchStatus getStatus() {
        return status;
    }

    public void setStatus(MatchStatus status) {
        this.status = status;
    }
    
    public void setPhase(MatchPhase phase) {
        this.phase = phase;
    }
    
    public MatchPhase getPhase() {
        return phase;
    }

}