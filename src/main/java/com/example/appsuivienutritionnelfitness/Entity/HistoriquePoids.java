package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Enregistre chaque mesure de poids d'un client avec sa date.
 * Une ligne est créée automatiquement à chaque modification du profil
 * (si le poids a changé) et aussi lors de l'inscription initiale.
 *
 * Relation : plusieurs mesures → un client (ManyToOne).
 */
@Entity
@Table(name = "historique_poids")
public class HistoriquePoids {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Client concerné par cette mesure. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    /** Valeur du poids enregistrée (en kg). */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal poids;

    /** Date et heure exactes de l'enregistrement. */
    @Column(name = "date_mesure", nullable = false)
    private LocalDateTime dateMesure;

    /** Note optionnelle : "après sport", "matin", etc. */
    @Column(length = 200)
    private String note;

    public HistoriquePoids() {}

    /** Constructeur rapide utilisé dans le service. */
    public HistoriquePoids(Client client, BigDecimal poids, LocalDateTime dateMesure) {
        this.client = client;
        this.poids = poids;
        this.dateMesure = dateMesure;
    }

    public Integer getId() { return id; }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public BigDecimal getPoids() { return poids; }
    public void setPoids(BigDecimal poids) { this.poids = poids; }

    public LocalDateTime getDateMesure() { return dateMesure; }
    public void setDateMesure(LocalDateTime dateMesure) { this.dateMesure = dateMesure; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
