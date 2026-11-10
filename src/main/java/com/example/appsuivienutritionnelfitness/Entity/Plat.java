package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Un plat = une portion. Les quantités des ingrédients sont celles d'UNE portion ;
 * les macros sont calculées par recalculerMacros() et mises en cache dans les colonnes *_portion.
 */
@Entity
@Table(name = "plat")
public class Plat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nom_fr", nullable = false, length = 150) private String nomFr;
    @Column(name = "nom_ar", length = 150) private String nomAr;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(columnDefinition = "TEXT") private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_repas", nullable = false)
    private TypeRepas typeRepas;

    /** null = plat global (catalogue de l'application). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "createur_id")
    private Professionnel createur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Visibilite visibilite = Visibilite.PRIVE;

    @Column(name = "kcal_portion", nullable = false) private BigDecimal kcalPortion = BigDecimal.ZERO;
    @Column(name = "proteines_portion", nullable = false) private BigDecimal proteinesPortion = BigDecimal.ZERO;
    @Column(name = "glucides_portion", nullable = false) private BigDecimal glucidesPortion = BigDecimal.ZERO;
    @Column(name = "lipides_portion", nullable = false) private BigDecimal lipidesPortion = BigDecimal.ZERO;
    @Column(name = "fibres_portion", nullable = false) private BigDecimal fibresPortion = BigDecimal.ZERO;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(nullable = false)
    private boolean actif = true;

    @OneToMany(mappedBy = "plat", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<PlatAliment> ingredients = new ArrayList<>();

    @OneToMany(mappedBy = "plat", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    @BatchSize(size = 50)
    private List<PlatImage> images = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "plat_objectif",
            joinColumns = @JoinColumn(name = "plat_id"),
            inverseJoinColumns = @JoinColumn(name = "objectif_id"))
    @BatchSize(size = 50)
    private Set<Objectif> objectifs = new HashSet<>();

    @ManyToMany
    @JoinTable(name = "plat_tag",
            joinColumns = @JoinColumn(name = "plat_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    @BatchSize(size = 50)
    private Set<TagRegime> tags = new HashSet<>();

    @PrePersist
    void avantInsertion() {
        if (dateCreation == null) dateCreation = LocalDateTime.now();
    }

    /** À appeler après toute modification des ingrédients. */
    public void recalculerMacros() {
        BigDecimal cent = BigDecimal.valueOf(100);
        BigDecimal kcal = BigDecimal.ZERO, prot = BigDecimal.ZERO, gluc = BigDecimal.ZERO,
                lip = BigDecimal.ZERO, fib = BigDecimal.ZERO;
        for (PlatAliment pa : ingredients) {
            BigDecimal f = pa.getQuantiteG().divide(cent, 6, RoundingMode.HALF_UP);
            Aliment a = pa.getAliment();
            kcal = kcal.add(a.getKcal100g().multiply(f));
            prot = prot.add(a.getProteines100g().multiply(f));
            gluc = gluc.add(a.getGlucides100g().multiply(f));
            lip = lip.add(a.getLipides100g().multiply(f));
            fib = fib.add(a.getFibres100g().multiply(f));
        }
        kcalPortion = kcal.setScale(2, RoundingMode.HALF_UP);
        proteinesPortion = prot.setScale(2, RoundingMode.HALF_UP);
        glucidesPortion = gluc.setScale(2, RoundingMode.HALF_UP);
        lipidesPortion = lip.setScale(2, RoundingMode.HALF_UP);
        fibresPortion = fib.setScale(2, RoundingMode.HALF_UP);
    }

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNomFr() { return nomFr; }
    public void setNomFr(String nomFr) { this.nomFr = nomFr; }

    public String getNomAr() { return nomAr; }
    public void setNomAr(String nomAr) { this.nomAr = nomAr; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public TypeRepas getTypeRepas() { return typeRepas; }
    public void setTypeRepas(TypeRepas typeRepas) { this.typeRepas = typeRepas; }

    public Professionnel getCreateur() { return createur; }
    public void setCreateur(Professionnel createur) { this.createur = createur; }

    public Visibilite getVisibilite() { return visibilite; }
    public void setVisibilite(Visibilite visibilite) { this.visibilite = visibilite; }

    public BigDecimal getKcalPortion() { return kcalPortion; }
    public void setKcalPortion(BigDecimal kcalPortion) { this.kcalPortion = kcalPortion; }

    public BigDecimal getProteinesPortion() { return proteinesPortion; }
    public void setProteinesPortion(BigDecimal proteinesPortion) { this.proteinesPortion = proteinesPortion; }

    public BigDecimal getGlucidesPortion() { return glucidesPortion; }
    public void setGlucidesPortion(BigDecimal glucidesPortion) { this.glucidesPortion = glucidesPortion; }

    public BigDecimal getLipidesPortion() { return lipidesPortion; }
    public void setLipidesPortion(BigDecimal lipidesPortion) { this.lipidesPortion = lipidesPortion; }

    public BigDecimal getFibresPortion() { return fibresPortion; }
    public void setFibresPortion(BigDecimal fibresPortion) { this.fibresPortion = fibresPortion; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public List<PlatAliment> getIngredients() { return ingredients; }
    public void setIngredients(List<PlatAliment> ingredients) { this.ingredients = ingredients; }

    public List<PlatImage> getImages() { return images; }
    public void setImages(List<PlatImage> images) { this.images = images; }

    public Set<Objectif> getObjectifs() { return objectifs; }
    public void setObjectifs(Set<Objectif> objectifs) { this.objectifs = objectifs; }

    public Set<TagRegime> getTags() { return tags; }
    public void setTags(Set<TagRegime> tags) { this.tags = tags; }
}
