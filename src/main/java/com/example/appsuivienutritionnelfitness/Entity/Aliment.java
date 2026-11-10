package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** Valeurs nutritionnelles pour 100 g. */
@Entity
@Table(name = "aliment")
public class Aliment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nom_fr", nullable = false, length = 120)
    private String nomFr;

    @Column(name = "nom_ar", length = 120)
    private String nomAr;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categorie_id", nullable = false)
    private CategorieAliment categorie;

    @Column(name = "kcal_100g", nullable = false) private BigDecimal kcal100g;
    @Column(name = "proteines_100g", nullable = false) private BigDecimal proteines100g = BigDecimal.ZERO;
    @Column(name = "glucides_100g", nullable = false) private BigDecimal glucides100g = BigDecimal.ZERO;
    @Column(name = "lipides_100g", nullable = false) private BigDecimal lipides100g = BigDecimal.ZERO;
    @Column(name = "fibres_100g", nullable = false) private BigDecimal fibres100g = BigDecimal.ZERO;

    @Column(length = 100)
    private String source;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private boolean actif = true;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNomFr() { return nomFr; }
    public void setNomFr(String nomFr) { this.nomFr = nomFr; }

    public String getNomAr() { return nomAr; }
    public void setNomAr(String nomAr) { this.nomAr = nomAr; }

    public CategorieAliment getCategorie() { return categorie; }
    public void setCategorie(CategorieAliment categorie) { this.categorie = categorie; }

    public BigDecimal getKcal100g() { return kcal100g; }
    public void setKcal100g(BigDecimal kcal100g) { this.kcal100g = kcal100g; }

    public BigDecimal getProteines100g() { return proteines100g; }
    public void setProteines100g(BigDecimal proteines100g) { this.proteines100g = proteines100g; }

    public BigDecimal getGlucides100g() { return glucides100g; }
    public void setGlucides100g(BigDecimal glucides100g) { this.glucides100g = glucides100g; }

    public BigDecimal getLipides100g() { return lipides100g; }
    public void setLipides100g(BigDecimal lipides100g) { this.lipides100g = lipides100g; }

    public BigDecimal getFibres100g() { return fibres100g; }
    public void setFibres100g(BigDecimal fibres100g) { this.fibres100g = fibres100g; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
}
