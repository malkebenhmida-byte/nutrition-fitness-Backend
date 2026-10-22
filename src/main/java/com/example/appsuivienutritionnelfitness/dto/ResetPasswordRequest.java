package com.example.appsuivienutritionnelfitness.dto;

/**
 * Requête de réinitialisation du mot de passe.
 * L'utilisateur fournit le token reçu par email et
 * son nouveau mot de passe.
 */
public class ResetPasswordRequest {
    private String token;
    private String nouveauMotDePasse;

    public ResetPasswordRequest() {}

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getNouveauMotDePasse() {
        return nouveauMotDePasse;
    }

    public void setNouveauMotDePasse(String nouveauMotDePasse) {
        this.nouveauMotDePasse = nouveauMotDePasse;
    }
}
