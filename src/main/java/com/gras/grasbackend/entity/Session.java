package com.gras.grasbackend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "sessions")
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    @ManyToOne
    @JoinColumn(name = "poste_id")
    private Poste poste;

    @ManyToOne
    @JoinColumn(name = "tarif_id")
    private Tarif tarif;

    @ManyToOne
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(length = 50)
    private String statut;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "paused_at")
    private LocalDateTime pausedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "duree_initial_minutes")
    private Integer dureeInitialMinutes;

    @Column(name = "temps_restants_secondes")
    private Long tempsRestantsSeconds;

    @Column(name = "prix_applique", precision = 20, scale = 6)
    private BigDecimal prixApplique;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public Session() {
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Poste getPoste() {
        return poste;
    }

    public void setPoste(Poste poste) {
        this.poste = poste;
    }

    public Tarif getTarif() {
        return tarif;
    }

    public void setTarif(Tarif tarif) {
        this.tarif = tarif;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getPausedAt() {
        return pausedAt;
    }

    public void setPausedAt(LocalDateTime pausedAt) {
        this.pausedAt = pausedAt;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(LocalDateTime endedAt) {
        this.endedAt = endedAt;
    }

    public Integer getDureeInitialMinutes() {
        return dureeInitialMinutes;
    }

    public void setDureeInitialMinutes(Integer dureeInitialMinutes) {
        this.dureeInitialMinutes = dureeInitialMinutes;
    }

    public Long getTempsRestantsSeconds() {
        return tempsRestantsSeconds;
    }

    public void setTempsRestantsSeconds(Long tempsRestantsSeconds) {
        this.tempsRestantsSeconds = tempsRestantsSeconds;
    }

    public BigDecimal getPrixApplique() {
        return prixApplique;
    }

    public void setPrixApplique(BigDecimal prixApplique) {
        this.prixApplique = prixApplique;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
