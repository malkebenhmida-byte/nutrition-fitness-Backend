package com.example.appsuivienutritionnelfitness.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class RegisterRequest {
    private String nom;
    private String prenom;
    private String email;
    private String numTel;
    private String motDePasse;
    private LocalDate dateNaissance;
    private String sexe;
    private String objectif;
    private BigDecimal poids;
    private BigDecimal taille;
    public RegisterRequest() {}

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getNumTel() { return numTel; }
    public void setNumTel(String numTel) { this.numTel = numTel; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }


    public String getSexe() { return sexe; }
    public void setSexe(String sexe) { this.sexe = sexe; }

    public String getObjectif() { return objectif; }
    public void setObjectif(String objectif) { this.objectif = objectif; }

    public BigDecimal getTaille() {
        return taille ;
    }
    public void setTaille(BigDecimal taille) { this.taille = taille; }

    public BigDecimal getPoids() {
        return poids ;
    }
    public void setPoids(BigDecimal poids) { this.poids = poids; }
}