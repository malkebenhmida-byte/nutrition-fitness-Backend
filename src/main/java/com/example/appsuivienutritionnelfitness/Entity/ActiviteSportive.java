package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Activité physique saisie par le CLIENT lui-même (US19/US20/US22 — phase 2).
 * À ne pas confondre avec Seance : une séance est un programme créé par un
 * professionnel, une activité est un effort déclaré par l'utilisateur
 * (date, durée, intensité) avec ses calories dépensées estimées.
 */
@Entity
@Table(name = "activite",
       indexes = @Index(name = "idx_activite_client_date", columnList = "client_id, date_activite"))
public class ActiviteSportive {

    /** Intensité déclarée par l'utilisateur. */
    public enum Intensite { FAIBLE, MODEREE, ELEVEE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Client qui a réalisé l'activité. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    /** Exercice de la bibliothèque si l'activité en référence un (optionnel). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercice_id")
    private Exercice exercice;

    /** Libellé de l'activité (nom de l'exercice ou saisie libre). */
    @Column(nullable = false, length = 100)
    private String nom;

    /** Date et heure de réalisation. */
    @Column(name = "date_activite", nullable = false)
    private LocalDateTime dateActivite;

    /** Durée en minutes (> 0). */
    @Column(name = "duree_minutes", nullable = false)
    private Integer dureeMinutes;

    /** Intensité : FAIBLE / MODEREE / ELEVEE. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Intensite intensite;

    /** Calories dépensées estimées au moment de l'enregistrement. */
    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal calories;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    void avantInsertion() {
        if (dateCreation == null) dateCreation = LocalDateTime.now();
        if (dateActivite == null) dateActivite = dateCreation;
    }

    // ----------------------------------------------------------------
    // Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public Exercice getExercice() { return exercice; }
    public void setExercice(Exercice exercice) { this.exercice = exercice; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public LocalDateTime getDateActivite() { return dateActivite; }
    public void setDateActivite(LocalDateTime dateActivite) { this.dateActivite = dateActivite; }

    public Integer getDureeMinutes() { return dureeMinutes; }
    public void setDureeMinutes(Integer dureeMinutes) { this.dureeMinutes = dureeMinutes; }

    public Intensite getIntensite() { return intensite; }
    public void setIntensite(Intensite intensite) { this.intensite = intensite; }

    public BigDecimal getCalories() { return calories; }
    public void setCalories(BigDecimal calories) { this.calories = calories; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
