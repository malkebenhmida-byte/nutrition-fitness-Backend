package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entité représentant un professionnel (nutritionniste ou coach sportif).
 * US26 — Sprint 2
 */
@Entity
@Table(name = "professionnel")
public class Professionnel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 50)
    private String nom;

    @Column(nullable = false, length = 50)
    private String prenom;

    @Column(nullable = false, length = 100, unique = true)
    private String email;

    @Column(name = "mot_de_passe", nullable = false, length = 255)
    private String motDePasse;

    @Column(name = "num_tel", length = 8)
    private String numTel;

    /** nutritionniste ou coach */
    @Column(nullable = false, length = 30)
    private String type;

    /** HOMME ou FEMME */
    @Column(length = 10)
    private String sexe;

    /** Nom du fichier CV PDF stocké dans uploads/cv/ */
    @Column(name = "numero_professionnel", length = 255)
    private String numeroProfessionnel;

    /** Compte activé par un admin après validation du justificatif */
    @Column(nullable = false)
    private Boolean actif = false;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    /** Token pour réinitialisation du mot de passe */
    @Column(name = "reset_token", length = 255)
    private String resetToken;

    @Column(name = "reset_token_expiration")
    private LocalDateTime resetTokenExpiration;

    // ----------------------------------------------------------------
    // Getters / Setters
    // ----------------------------------------------------------------

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public String getNumTel() {
        return numTel;
    }

    public void setNumTel(String numTel) {
        this.numTel = numTel;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSexe() {
        return sexe;
    }

    public void setSexe(String sexe) {
        this.sexe = sexe;
    }

    public String getNumeroProfessionnel() {
        return numeroProfessionnel;
    }

    public void setNumeroProfessionnel(String numeroProfessionnel) {
        this.numeroProfessionnel = numeroProfessionnel;
    }

    public Boolean getActif() {
        return actif;
    }

    public void setActif(Boolean actif) {
        this.actif = actif;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public String getResetToken() {
        return resetToken;
    }

    public void setResetToken(String resetToken) {
        this.resetToken = resetToken;
    }

    public LocalDateTime getResetTokenExpiration() {
        return resetTokenExpiration;
    }

    public void setResetTokenExpiration(LocalDateTime resetTokenExpiration) {
        this.resetTokenExpiration = resetTokenExpiration;
    }
}
