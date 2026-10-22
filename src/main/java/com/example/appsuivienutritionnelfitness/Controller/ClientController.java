package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.dto.RegisterRequest;
import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Service.ClientService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    // US3/US4/US5 : récupérer les informations du profil connecté.
    @GetMapping("/profil")
    public ResponseEntity<?> consulterProfil(HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Veuillez vous connecter."));
        }
        Client client = clientService.getClientById(clientId).orElse(null);
        if (client == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Profil introuvable."));
        }
        Map<String, Object> profil = new java.util.HashMap<>();
        profil.put("nom", client.getNom());
        profil.put("prenom", client.getPrenom());
        profil.put("email", client.getEmail());
        profil.put("age", client.getAge());
        profil.put("poids", client.getPoids());
        profil.put("taille", client.getTaille());
        profil.put("sexe", client.getSexe() == null ? null : client.getSexe().name());
        profil.put("objectif", client.getObjectif() == null ? null : client.getObjectif().name());
        return ResponseEntity.ok(profil);
    }

    // MODIFIER LE PROFIL DU CLIENT CONNECTÉ
    @PutMapping("/profil")
    public ResponseEntity<?> modifierProfil(
            @RequestBody RegisterRequest request,
            HttpSession session) {

        Integer clientId = (Integer) session.getAttribute("clientId");

        if (clientId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message",
                            "Veuillez vous connecter."));
        }

        Client client = clientService.getClientById(clientId)
                .orElse(null);

        if (client == null) {
            session.invalidate();
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message",
                            "Profil introuvable."));
        }

        if (request.getNom() == null || request.getNom().isBlank()
                || request.getPrenom() == null
                || request.getPrenom().isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message",
                            "Le nom et le prénom sont obligatoires."));
        }

        Integer age = request.getAge();
        BigDecimal poids = request.getPoids();
        BigDecimal taille = request.getTaille();

        if (age == null || age < 18 || age > 100) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Âge invalide."));
        }

        if (poids == null
                || poids.compareTo(new BigDecimal("20")) < 0
                || poids.compareTo(new BigDecimal("350")) > 0) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Poids invalide."));
        }

        if (taille == null
                || taille.compareTo(new BigDecimal("0.80")) < 0
                || taille.compareTo(new BigDecimal("2.50")) > 0) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Taille invalide."));
        }

        if (request.getSexe() == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Veuillez choisir le sexe."));
        }

        try {
            client.setSexe(Client.Sexe.valueOf(
                    request.getSexe().trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Sexe invalide."));
        }

        if (request.getObjectif() == null
                || request.getObjectif().isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Veuillez choisir un objectif."));
        }

        try {
            client.setObjectif(Client.Objectif.valueOf(
                    request.getObjectif().trim().toLowerCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Objectif invalide."));
        }

        client.setNom(request.getNom().trim());
        client.setPrenom(request.getPrenom().trim());
        client.setAge(age);
        client.setPoids(poids);
        client.setTaille(taille);

        clientService.saveClient(client);

        return ResponseEntity.ok(Map.of(
                "message", "Profil modifié avec succès.",
                "id", client.getId(),
                "nom", client.getNom(),
                "prenom", client.getPrenom(),
                "objectif", client.getObjectif().name()
        ));
    }

    // SUPPRIMER LE COMPTE DU CLIENT CONNECTÉ
    @DeleteMapping("/profil")
    public ResponseEntity<?> supprimerProfil(HttpSession session) {

        Integer clientId = (Integer) session.getAttribute("clientId");

        if (clientId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message",
                            "Veuillez vous connecter."));
        }

        if (!clientService.getClientById(clientId).isPresent()) {
            session.invalidate();

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message",
                            "Profil introuvable."));
        }

        clientService.deleteClient(clientId);
        session.invalidate();

        return ResponseEntity.ok(Map.of(
                "message", "Compte supprimé avec succès."
        ));
    }
}
