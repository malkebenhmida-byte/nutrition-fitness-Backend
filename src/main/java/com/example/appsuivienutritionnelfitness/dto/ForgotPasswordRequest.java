package com.example.appsuivienutritionnelfitness.dto;

/**
 * Requête de mot de passe oublié.
 * L'utilisateur saisit son email pour recevoir un lien
 * de réinitialisation.
 */
public class ForgotPasswordRequest {
    private String email;

    public ForgotPasswordRequest() {}

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
