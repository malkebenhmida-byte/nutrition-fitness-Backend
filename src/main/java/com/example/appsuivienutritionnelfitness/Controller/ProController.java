package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import com.example.appsuivienutritionnelfitness.Repository.ProfessionnelRepository;
import com.example.appsuivienutritionnelfitness.Service.EmailService;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Contrôleur pour l'espace professionnel (nutritionniste / coach).
 * US26, US27, US29, US30 — Sprint 2 — Balloumi Safa
 */
@RestController
@RequestMapping("/api/pro")
public class ProController {

    private static final Logger log = LoggerFactory.getLogger(ProController.class);

    private final ProfessionnelRepository proRepository;
    private final ClientRepository clientRepository;
    private final EmailService emailService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${app.url:http://localhost:8081}")
    private String appUrl;

    public ProController(ProfessionnelRepository proRepository,
                         ClientRepository clientRepository,
                         EmailService emailService) {
        this.proRepository = proRepository;
        this.clientRepository = clientRepository;
        this.emailService = emailService;
    }

    // ----------------------------------------------------------------
    //  VALIDATION HELPERS
    // ----------------------------------------------------------------

    private boolean emailValide(String email) {
        return email != null &&
               Pattern.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", email);
    }

    private boolean motDePasseValide(String mdp) {
        return mdp != null
                && mdp.length() >= 8
                && mdp.length() <= 12
                && mdp.matches(".*[A-Z].*")
                && mdp.matches(".*[a-z].*")
                && mdp.matches(".*[0-9].*")
                && mdp.matches(".*[^a-zA-Z0-9].*");
    }

    private String genererToken() {
        return UUID.randomUUID().toString();
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of("message", message));
    }

    // ----------------------------------------------------------------
    //  US26 : INSCRIPTION DU PROFESSIONNEL
    // ----------------------------------------------------------------

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> request) {

        String nom = request.get("nom");
        String prenom = request.get("prenom");
        String email = request.get("email");
        String motDePasse = request.get("motDePasse");
        String numTel = request.get("numTel");
        String type = request.get("type");
        String numeroProfessionnel = request.get("numeroProfessionnel");

        // Validation des champs obligatoires
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le nom et le prénom sont obligatoires.");
        }

        if (!emailValide(email)) {
            return erreur(HttpStatus.BAD_REQUEST, "Veuillez saisir une adresse email valide.");
        }

        if (!motDePasseValide(motDePasse)) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le mot de passe doit contenir 8 à 12 caractères, " +
                    "une majuscule, une minuscule, un chiffre et un symbole.");
        }

        if (numTel == null || !numTel.matches("[0-9]{8}")) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le numéro de téléphone doit contenir 8 chiffres.");
        }

        if (type == null || (!type.equals("nutritionniste") && !type.equals("coach"))) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le type doit être 'nutritionniste' ou 'coach'.");
        }

        if (numeroProfessionnel == null || numeroProfessionnel.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le numéro professionnel ou justificatif est obligatoire.");
        }

        String emailNormalise = email.trim().toLowerCase();

        if (proRepository.existsByEmail(emailNormalise)) {
            return erreur(HttpStatus.CONFLICT,
                    "Cette adresse email est déjà utilisée.");
        }

        // Création du professionnel
        Professionnel pro = new Professionnel();
        pro.setNom(nom.trim());
        pro.setPrenom(prenom.trim());
        pro.setEmail(emailNormalise);
        pro.setMotDePasse(passwordEncoder.encode(motDePasse));
        pro.setNumTel(numTel);
        pro.setType(type);
        pro.setNumeroProfessionnel(numeroProfessionnel.trim());
        pro.setActif(false); // activé après validation admin
        pro.setDateCreation(LocalDateTime.now());

        proRepository.save(pro);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Compte créé avec succès. Votre compte sera activé après validation.",
                "email", emailNormalise,
                "actif", false
        ));
    }

    // ----------------------------------------------------------------
    //  US26 : CONNEXION DU PROFESSIONNEL
    // ----------------------------------------------------------------

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request,
                                   HttpSession session) {

        String email = request.get("email");
        String motDePasse = request.get("motDePasse");

        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Veuillez saisir votre email et votre mot de passe.");
        }

        String emailNormalise = email.trim().toLowerCase();

        Professionnel pro = proRepository.findByEmail(emailNormalise).orElse(null);

        if (pro == null || !passwordEncoder.matches(motDePasse, pro.getMotDePasse())) {
            return erreur(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect.");
        }

        if (!pro.getActif()) {
            Map<String, Object> body = new HashMap<>();
            body.put("message", "Votre compte est en attente de validation par un administrateur.");
            body.put("actif", false);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
        }

        session.setAttribute("proId", pro.getId());

        Map<String, Object> body = new HashMap<>();
        body.put("message", "Connexion réussie.");
        body.put("id", pro.getId());
        body.put("nom", pro.getNom());
        body.put("prenom", pro.getPrenom());
        body.put("email", pro.getEmail());
        body.put("type", pro.getType());
        body.put("actif", true);
        return ResponseEntity.ok(body);
    }

    // ----------------------------------------------------------------
    //  US26 : DÉCONNEXION
    // ----------------------------------------------------------------

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Déconnexion réussie."));
    }

    // ----------------------------------------------------------------
    //  US26 : MOT DE PASSE OUBLIÉ
    // ----------------------------------------------------------------

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> request) {

        String email = request.get("email");

        if (!emailValide(email)) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Veuillez saisir une adresse email valide.");
        }

        String emailNormalise = email.trim().toLowerCase();
        Professionnel pro = proRepository.findByEmail(emailNormalise).orElse(null);

        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Cet e-mail n'existe pas.");
        }

        String token = genererToken();
        pro.setResetToken(token);
        pro.setResetTokenExpiration(LocalDateTime.now().plusMinutes(15));
        proRepository.save(pro);

        try {
            // Réutilise le service email existant
            emailService.envoyerEmailResetPasswordPro(emailNormalise, token);
        } catch (Exception e) {
            log.error("Échec envoi email reset pro à {} : {}", emailNormalise, e.getMessage());
        }

        return ResponseEntity.ok(Map.of(
                "message", "Un lien de réinitialisation a été envoyé à " + emailNormalise + "."
        ));
    }

    // ----------------------------------------------------------------
    //  US26 : RÉINITIALISATION DU MOT DE PASSE
    // ----------------------------------------------------------------

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> request) {

        String token = request.get("token");
        String nouveauMotDePasse = request.get("nouveauMotDePasse");

        if (token == null || token.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le token est obligatoire.");
        }

        if (!motDePasseValide(nouveauMotDePasse)) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le mot de passe doit contenir 8 à 12 caractères, " +
                    "une majuscule, une minuscule, un chiffre et un symbole.");
        }

        Professionnel pro = proRepository.findByResetToken(token).orElse(null);

        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Token invalide.");
        }

        if (pro.getResetTokenExpiration() != null &&
            pro.getResetTokenExpiration().isBefore(LocalDateTime.now())) {
            return erreur(HttpStatus.GONE, "Le token a expiré.");
        }

        pro.setMotDePasse(passwordEncoder.encode(nouveauMotDePasse));
        pro.setResetToken(null);
        pro.setResetTokenExpiration(null);
        proRepository.save(pro);

        return ResponseEntity.ok(Map.of(
                "message", "Mot de passe réinitialisé avec succès."
        ));
    }

    // ----------------------------------------------------------------
    //  US27 : LISTE DES CLIENTS DU PROFESSIONNEL
    // ----------------------------------------------------------------

    @GetMapping("/clients")
    public ResponseEntity<?> mesClients(HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        // Pour l'instant retourne tous les clients (à filtrer par relation pro↔client à Sprint 3)
        List<Map<String, Object>> result = clientRepository.findAll().stream()
                .map(c -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", c.getId());
                    map.put("nom", c.getNom());
                    map.put("prenom", c.getPrenom());
                    map.put("email", c.getEmail());
                    map.put("age", c.getAge());
                    map.put("objectif", c.getObjectif() != null ? c.getObjectif().name() : null);
                    map.put("poids", c.getPoids());
                    map.put("taille", c.getTaille());
                    map.put("sexe", c.getSexe() != null ? c.getSexe().name() : null);
                    return map;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    // ----------------------------------------------------------------
    //  US29 : DONNÉES D'UN CLIENT SPÉCIFIQUE
    // ----------------------------------------------------------------

    @GetMapping("/clients/{clientId}")
    public ResponseEntity<?> getClient(@PathVariable Integer clientId,
                                       HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        Map<String, Object> map = new HashMap<>();
        map.put("id", client.getId());
        map.put("nom", client.getNom());
        map.put("prenom", client.getPrenom());
        map.put("email", client.getEmail());
        map.put("age", client.getAge());
        map.put("objectif", client.getObjectif() != null ? client.getObjectif().name() : null);
        map.put("poids", client.getPoids());
        map.put("taille", client.getTaille());
        map.put("sexe", client.getSexe() != null ? client.getSexe().name() : null);

        return ResponseEntity.ok(map);
    }

    // ----------------------------------------------------------------
    //  US29 : HISTORIQUE DU POIDS (données simulées — à remplacer par
    //          un vrai journal quand la table sera créée)
    // ----------------------------------------------------------------

    @GetMapping("/clients/{clientId}/poids")
    public ResponseEntity<?> getPoidsHistorique(@PathVariable Integer clientId,
                                                 @RequestParam(defaultValue = "30") int jours,
                                                 HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        // Données simulées : poids actuel du profil ± légères variations
        // À remplacer quand le journal de poids sera implémenté
        java.util.List<Map<String, Object>> historique = new java.util.ArrayList<>();
        if (client.getPoids() != null) {
            double poidsBase = client.getPoids().doubleValue();
            java.time.LocalDate debut = java.time.LocalDate.now().minusDays(jours);
            java.util.Random rnd = new java.util.Random(clientId);
            double poidsCourant = poidsBase + (rnd.nextDouble() * 4 - 2);

            for (int i = 0; i <= jours; i += Math.max(1, jours / 10)) {
                Map<String, Object> point = new HashMap<>();
                point.put("date", debut.plusDays(i).toString());
                point.put("poids", Math.round(poidsCourant * 10.0) / 10.0);
                historique.add(point);
                poidsCourant += (rnd.nextDouble() * 0.6 - 0.3);
            }
        }

        // Calcul simplifié de l'objectif atteint
        boolean objectifAtteint = false;
        if (client.getObjectif() != null && !historique.isEmpty()) {
            double premier = ((Number) historique.get(0).get("poids")).doubleValue();
            double dernier = ((Number) historique.get(historique.size() - 1).get("poids")).doubleValue();
            objectifAtteint = switch (client.getObjectif().name()) {
                case "perdre_poids" -> dernier < premier;
                case "gagne_poids" -> dernier > premier;
                case "maintenir_masse" -> Math.abs(dernier - premier) < 1.0;
                default -> false;
            };
        }

        return ResponseEntity.ok(Map.of(
                "historique", historique,
                "objectifAtteint", objectifAtteint
        ));
    }
}
