package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "plan_repas")
public class PlanRepas {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private PlanNutritionnel plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plat_id", nullable = false)
    private Plat plat;

    /** 1 = lundi ... 7 = dimanche */
    @Column(nullable = false)
    private Integer jour;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_repas", nullable = false)
    private TypeRepas typeRepas;

    @Column(name = "nb_portions", nullable = false)
    private BigDecimal nbPortions = BigDecimal.ONE;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public PlanNutritionnel getPlan() { return plan; }
    public void setPlan(PlanNutritionnel plan) { this.plan = plan; }

    public Plat getPlat() { return plat; }
    public void setPlat(Plat plat) { this.plat = plat; }

    public Integer getJour() { return jour; }
    public void setJour(Integer jour) { this.jour = jour; }

    public TypeRepas getTypeRepas() { return typeRepas; }
    public void setTypeRepas(TypeRepas typeRepas) { this.typeRepas = typeRepas; }

    public BigDecimal getNbPortions() { return nbPortions; }
    public void setNbPortions(BigDecimal nbPortions) { this.nbPortions = nbPortions; }
}
