package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;


@Entity
@Table(name = "categorie_aliment")
public class CategorieAliment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nom_fr", nullable = false, unique = true, length = 60)
    private String nomFr;

    @Column(name = "nom_ar", length = 60)
    private String nomAr;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNomFr() { return nomFr; }
    public void setNomFr(String nomFr) { this.nomFr = nomFr; }

    public String getNomAr() { return nomAr; }
    public void setNomAr(String nomAr) { this.nomAr = nomAr; }
}
