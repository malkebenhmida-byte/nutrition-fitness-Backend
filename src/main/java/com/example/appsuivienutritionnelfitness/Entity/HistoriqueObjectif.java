package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Enregistre chaque changement d'objectif d'un client avec sa date.
 * Une ligne est créée automatiquement à chaque modification du profil
 * (si l'objectif a changé) et aussi lors de l'inscription initiale.
 *
 * Relation : plusieurs changements → un client (ManyToOne).
 */
@Entity
@Table(name = "historique_objectif")
public class HistoriqueObjectif {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Client concerné par ce changement d'objectif. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    /** Nouvel objectif défini par le client. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Client.Objectif objectif;

    /** Date et heure exactes du changement d'objectif. */
    @Column(name = "date_changement", nullable = false)
    private LocalDateTime dateChangement;

    public HistoriqueObjectif() {}

    /** Constructeur rapide utilisé dans le service. */
    public HistoriqueObjectif(Client client, Client.Objectif objectif,
                               LocalDateTime dateChangement) {
        this.client = client;
        this.objectif = objectif;
        this.dateChangement = dateChangement;
    }

    public Integer getId() { return id; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public Client.Objectif getObjectif() { return objectif; }
    public void setObjectif(Client.Objectif objectif) { this.objectif = objectif; }

    public LocalDateTime getDateChangement() { return dateChangement; }
    public void setDateChangement(LocalDateTime dateChangement) {
        this.dateChangement = dateChangement;
    }
}
