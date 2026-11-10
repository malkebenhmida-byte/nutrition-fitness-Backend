package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plan_nutritionnel")
public class PlanNutritionnel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nutritionniste_id", nullable = false)
    private Professionnel nutritionniste;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "objectif_id", nullable = false)
    private Objectif objectif;

    @Column(length = 150) private String titre;

    @Column(name = "date_debut", nullable = false) private LocalDate dateDebut;
    @Column(name = "date_fin") private LocalDate dateFin;

    @Column(name = "kcal_cible") private Integer kcalCible;
    @Column(name = "proteines_cible") private BigDecimal proteinesCible;
    @Column(name = "glucides_cible") private BigDecimal glucidesCible;
    @Column(name = "lipides_cible") private BigDecimal lipidesCible;

    @Column(columnDefinition = "TEXT") private String notes;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("jour ASC, id ASC")
    @BatchSize(size = 50)
    private List<PlanRepas> repas = new ArrayList<>();

    @PrePersist
    void avantInsertion() {
        if (dateCreation == null) dateCreation = LocalDateTime.now();
    }

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Professionnel getNutritionniste() { return nutritionniste; }
    public void setNutritionniste(Professionnel nutritionniste) { this.nutritionniste = nutritionniste; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public Objectif getObjectif() { return objectif; }
    public void setObjectif(Objectif objectif) { this.objectif = objectif; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public Integer getKcalCible() { return kcalCible; }
    public void setKcalCible(Integer kcalCible) { this.kcalCible = kcalCible; }

    public BigDecimal getProteinesCible() { return proteinesCible; }
    public void setProteinesCible(BigDecimal proteinesCible) { this.proteinesCible = proteinesCible; }

    public BigDecimal getGlucidesCible() { return glucidesCible; }
    public void setGlucidesCible(BigDecimal glucidesCible) { this.glucidesCible = glucidesCible; }

    public BigDecimal getLipidesCible() { return lipidesCible; }
    public void setLipidesCible(BigDecimal lipidesCible) { this.lipidesCible = lipidesCible; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public List<PlanRepas> getRepas() { return repas; }
    public void setRepas(List<PlanRepas> repas) { this.repas = repas; }
}
