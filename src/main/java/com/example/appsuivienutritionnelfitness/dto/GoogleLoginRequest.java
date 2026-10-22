package com.example.appsuivienutritionnelfitness.dto;

/**
 * Requête de connexion Google.
 * L'application Android envoie le jeton ID Google (idToken)
 * obtenu via Google Sign-In.
 */
public class GoogleLoginRequest {
    private String idToken;

    public GoogleLoginRequest() {}

    public String getIdToken() {
        return idToken;
    }

    public void setIdToken(String idToken) {
        this.idToken = idToken;
    }
}
