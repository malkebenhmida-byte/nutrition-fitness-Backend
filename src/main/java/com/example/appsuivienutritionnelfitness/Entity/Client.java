package com.example.appsuivienutritionnelfitness.Entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

@Entity
@Table(name = "client")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 30)
    private String nom;

    @Column(nullable = false, length = 30)
    private String prenom;

    @Column(nullable = false, length = 50, unique = true)
    private String email;

    @Column(name = "num_tel", length = 8)
    private String numTel;

    @Column(name = "mot_de_passe", nullable = false, length = 255)
    private String motDePasse;

    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Enumerated(EnumType.STRING)
    private Sexe sexe;

    @Column(precision = 5, scale = 2)
    private BigDecimal poids;

    @Column(precision = 3, scale = 2)
    private BigDecimal taille;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    private Objectif objectif;

    // --- Champs pour l'archivage ---

    /** true si le compte a été supprimé (archivé) */
    @Column(name = "archive", nullable = false)
    private Boolean archive = false;

    @Column(name = "date_suppression")
    private LocalDateTime dateSuppression;

    @Column(name = "email_verifie", nullable = false)
    private Boolean emailVerifie = false;

    @Column(name = "token_verification", length = 255)
    private String tokenVerification;

    @Column(name = "token_verification_expiration")
    private LocalDateTime tokenVerificationExpiration;

    // Identifiant Google (sub) pour la connexion Google
    @Column(name = "google_id", length = 255, unique = true)
    private String googleId;

    // Token Firebase Cloud Messaging pour les notifications push (app Android)
    @Column(name = "fcm_token", length = 512)
    private String fcmToken;

    // --- Champs pour la réinitialisation du mot de passe ---

    @Column(name = "reset_token", length = 255)
    private String resetToken;

    @Column(name = "reset_token_expiration")
    private LocalDateTime resetTokenExpiration;

    // --- Champs pour le changement d'email ---

    @Column(name = "nouvel_email", length = 50)
    private String nouvelEmail;

    public enum Sexe {
        HOMME, FEMME
    }
    public enum Objectif {
        perdre_poids,
        gagne_poids,
        maintenir_masse,
        ameliorer_condition,
    }
    public Client() {
    }

    public Integer getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNumTel() {
        return numTel;
    }

    public void setNumTel(String numTel) {
        this.numTel = numTel;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public BigDecimal getTaille() {
        return taille;
    }

    public void setTaille(BigDecimal taille) {
        this.taille = taille;
    }

    public BigDecimal getPoids() {
        return poids;
    }

    public void setPoids(BigDecimal poids) {
        this.poids = poids;
    }

    public void setSexe(Sexe sexe) {
        this.sexe = sexe;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    /** Calcule l'âge en années à partir de la date de naissance. */
    public int getAge() {
        if (dateNaissance == null) return 0;
        return Period.between(dateNaissance, LocalDate.now()).getYears();
    }

    public Sexe getSexe() {
        return sexe;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Objectif getObjectif() {
        return objectif;
    }

    public void setObjectif(Objectif objectif) {
        this.objectif = objectif;
    }

    public Boolean getEmailVerifie() {
        return emailVerifie;
    }

    public void setEmailVerifie(Boolean emailVerifie) {
        this.emailVerifie = emailVerifie;
    }

    public String getTokenVerification() {
        return tokenVerification;
    }

    public void setTokenVerification(String tokenVerification) {
        this.tokenVerification = tokenVerification;
    }

    public LocalDateTime getTokenVerificationExpiration() {
        return tokenVerificationExpiration;
    }

    public void setTokenVerificationExpiration(LocalDateTime tokenVerificationExpiration) {
        this.tokenVerificationExpiration = tokenVerificationExpiration;
    }

    public String getGoogleId() {
        return googleId;
    }

    public void setGoogleId(String googleId) {
        this.googleId = googleId;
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

    public Boolean getArchive() {
        return archive;
    }

    public void setArchive(Boolean archive) {
        this.archive = archive;
    }

    public LocalDateTime getDateSuppression() {
        return dateSuppression;
    }

    public void setDateSuppression(LocalDateTime dateSuppression) {
        this.dateSuppression = dateSuppression;
    }

    public String getNouvelEmail() {
        return nouvelEmail;
    }

    public void setNouvelEmail(String nouvelEmail) {
        this.nouvelEmail = nouvelEmail;
    }

    public String getFcmToken() {
        return fcmToken;
    }

    public void setFcmToken(String fcmToken) {
        this.fcmToken = fcmToken;
    }
}
