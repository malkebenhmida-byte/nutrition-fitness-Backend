package com.example.appsuivienutritionnelfitness.dto;

/**
 * Requête de changement d'adresse email.
 * L'utilisateur fournit son nouvel email et son mot de
 * passe actuel pour confirmer son identité.
 */
public class ChangeEmailRequest {
    private String nouvelEmail;
    private String motDePasse;

    public ChangeEmailRequest() {}

    public String getNouvelEmail() {
        return nouvelEmail;
    }

    public void setNouvelEmail(String nouvelEmail) {
        this.nouvelEmail = nouvelEmail;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
}
