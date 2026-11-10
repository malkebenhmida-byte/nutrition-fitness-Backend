package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Unité locale : « 1 baguette = 250 g », « 1 louche = 150 g »... */
@Entity
@Table(name = "unite_mesure")
public class UniteMesure {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aliment_id", nullable = false)
    private Aliment aliment;

    @Column(nullable = false, length = 60)
    private String libelle;

    @Column(name = "equivalent_g", nullable = false)
    private BigDecimal equivalentG;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Aliment getAliment() { return aliment; }
    public void setAliment(Aliment aliment) { this.aliment = aliment; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public BigDecimal getEquivalentG() { return equivalentG; }
    public void setEquivalentG(BigDecimal equivalentG) { this.equivalentG = equivalentG; }
}
