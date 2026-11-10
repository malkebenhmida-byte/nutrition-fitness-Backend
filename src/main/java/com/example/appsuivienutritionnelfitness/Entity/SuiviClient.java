package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Lien professionnel <-> client. Un professionnel ne voit que les clients dont le suivi est ACTIF. */
@Entity
@Table(name = "suivi_client")
public class SuiviClient {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professionnel_id", nullable = false)
    private Professionnel professionnel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutSuivi statut = StatutSuivi.EN_ATTENTE;

    @Column(name = "date_debut")
    private LocalDateTime dateDebut;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    void avantInsertion() {
        if (dateCreation == null) dateCreation = LocalDateTime.now();
    }

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Professionnel getProfessionnel() { return professionnel; }
    public void setProfessionnel(Professionnel professionnel) { this.professionnel = professionnel; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public StatutSuivi getStatut() { return statut; }
    public void setStatut(StatutSuivi statut) { this.statut = statut; }

    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
