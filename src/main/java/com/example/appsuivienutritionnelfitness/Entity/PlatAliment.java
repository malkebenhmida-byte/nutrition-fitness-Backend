package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "plat_aliment")
public class PlatAliment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plat_id", nullable = false)
    private Plat plat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aliment_id", nullable = false)
    private Aliment aliment;

    @Column(name = "quantite_g", nullable = false)
    private BigDecimal quantiteG;

    public PlatAliment() {}

    public PlatAliment(Plat plat, Aliment aliment, BigDecimal quantiteG) {
        this.plat = plat;
        this.aliment = aliment;
        this.quantiteG = quantiteG;
    }

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Plat getPlat() { return plat; }
    public void setPlat(Plat plat) { this.plat = plat; }

    public Aliment getAliment() { return aliment; }
    public void setAliment(Aliment aliment) { this.aliment = aliment; }

    public BigDecimal getQuantiteG() { return quantiteG; }
    public void setQuantiteG(BigDecimal quantiteG) { this.quantiteG = quantiteG; }
}
