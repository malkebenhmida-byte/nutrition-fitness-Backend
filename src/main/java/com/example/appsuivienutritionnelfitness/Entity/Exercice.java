package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

/**
 * Exercice prédéfini dans la bibliothèque sportive.
 * US30 — Sprint 2 — Balloumi Safa
 */
@Entity
@Table(name = "exercice")
public class Exercice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nom;

    /** debutant / intermediaire / avance */
    @Column(length = 30)
    private String niveau;

    @Column(length = 500)
    private String description;

    @Column(name = "muscles_cibles", length = 200)
    private String musclesCibles;

    @Column(name = "position_depart", length = 300)
    private String positionDepart;

    /** Étapes JSON ou texte libre */
    @Column(length = 1000)
    private String etapes;

    private Integer series;
    private Integer repetitions;

    /** Durée par série en secondes (pour les exercices à durée) */
    @Column(name = "duree_secondes")
    private Integer dureeSecondes;

    @Column(name = "repos_secondes")
    private Integer reposSecondes;

    @Column(name = "duree_estimee_minutes")
    private Integer dureeEstimeeMinutes;

    /** faible / moderee / elevee */
    @Column(length = 20)
    private String intensite;

    /** Nom du fichier photo dans /public/exercices/ */
    @Column(name = "photo", length = 100)
    private String photo;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getMusclesCibles() { return musclesCibles; }
    public void setMusclesCibles(String musclesCibles) { this.musclesCibles = musclesCibles; }

    public String getPositionDepart() { return positionDepart; }
    public void setPositionDepart(String positionDepart) { this.positionDepart = positionDepart; }

    public String getEtapes() { return etapes; }
    public void setEtapes(String etapes) { this.etapes = etapes; }

    public Integer getSeries() { return series; }
    public void setSeries(Integer series) { this.series = series; }

    public Integer getRepetitions() { return repetitions; }
    public void setRepetitions(Integer repetitions) { this.repetitions = repetitions; }

    public Integer getDureeSecondes() { return dureeSecondes; }
    public void setDureeSecondes(Integer dureeSecondes) { this.dureeSecondes = dureeSecondes; }

    public Integer getReposSecondes() { return reposSecondes; }
    public void setReposSecondes(Integer reposSecondes) { this.reposSecondes = reposSecondes; }

    public Integer getDureeEstimeeMinutes() { return dureeEstimeeMinutes; }
    public void setDureeEstimeeMinutes(Integer dureeEstimeeMinutes) { this.dureeEstimeeMinutes = dureeEstimeeMinutes; }

    public String getIntensite() { return intensite; }
    public void setIntensite(String intensite) { this.intensite = intensite; }

    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
}
