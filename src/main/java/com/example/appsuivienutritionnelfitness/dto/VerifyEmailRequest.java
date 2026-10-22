package com.example.appsuivienutritionnelfitness.dto;

/**
 * Requête de vérification d'email.
 * L'utilisateur fournit le token reçu par email pour
 * confirmer son adresse email.
 */
public class VerifyEmailRequest {
    private String token;

    public VerifyEmailRequest() {}

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
