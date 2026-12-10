package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Message échangé entre un professionnel et un client.
 * L'expéditeur est identifié par son rôle (PRO ou CLIENT) et son id.
 * Hibernate crée automatiquement la table "message" via ddl-auto=update.
 */
@Entity
@Table(name = "message",
       indexes = {
           @Index(name = "idx_msg_pro_client",
                  columnList = "professionnel_id, client_id"),
           @Index(name = "idx_msg_date",
                  columnList = "date_envoi")
       })
public class Message {

    public enum Expediteur { PRO, CLIENT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Professionnel concerné par cette conversation. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professionnel_id", nullable = false)
    private Professionnel professionnel;

    /** Client concerné par cette conversation. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    /** Qui a envoyé ce message. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Expediteur expediteur;

    /** Contenu du message (texte libre). */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    /** Date et heure d'envoi. */
    @Column(name = "date_envoi", nullable = false)
    private LocalDateTime dateEnvoi;

    /** true si le destinataire a lu le message. */
    @Column(nullable = false)
    private Boolean lu = false;

    @PrePersist
    void avantInsertion() {
        if (dateEnvoi == null) dateEnvoi = LocalDateTime.now();
    }

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Professionnel getProfessionnel() { return professionnel; }
    public void setProfessionnel(Professionnel professionnel) {
        this.professionnel = professionnel;
    }

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }

    public Expediteur getExpediteur() { return expediteur; }
    public void setExpediteur(Expediteur expediteur) { this.expediteur = expediteur; }

    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }

    public LocalDateTime getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public Boolean getLu() { return lu; }
    public void setLu(Boolean lu) { this.lu = lu; }
}
