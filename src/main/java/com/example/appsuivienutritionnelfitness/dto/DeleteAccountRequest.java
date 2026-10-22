package com.example.appsuivienutritionnelfitness.dto;

/**
 * Requête de suppression de compte.
 * L'utilisateur fournit son mot de passe pour confirmer
 * la suppression de manière sécurisée.
 */
public class DeleteAccountRequest {
    private String motDePasse;

    public DeleteAccountRequest() {}

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
}
