package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.dto.*;
import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import com.example.appsuivienutritionnelfitness.Service.ClientService;
import com.example.appsuivienutritionnelfitness.Service.EmailService;
import com.example.appsuivienutritionnelfitness.Service.HistoriqueService;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

        private static final Logger log = LoggerFactory.getLogger(AuthController.class);

        private final ClientRepository clientRepository;
        private final ClientService clientService;
        private final EmailService emailService;
        private final HistoriqueService historiqueService;
        private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

        @Value("${app.google.client-id:}")
        private String googleClientId;

        @Value("${app.google.web-client-id:}")
        private String googleWebClientId;

        public AuthController(ClientRepository clientRepository,
                        ClientService clientService,
                        EmailService emailService,
                        HistoriqueService historiqueService) {
                this.clientRepository = clientRepository;
                this.clientService = clientService;
                this.emailService = emailService;
                this.historiqueService = historiqueService;
        }

        // ----------------------------------------------------------------
        // OUTILS DE VALIDATION
        // ----------------------------------------------------------------

        // Vérifie : majuscule, minuscule, chiffre,
        // symbole et maximum 12 caractères.
        private boolean motDePasseValide(String mdp) {
                return mdp != null
                                && mdp.length() >= 8
                                && mdp.length() <= 12
                                && mdp.matches(".*[A-Z].*")
                                && mdp.matches(".*[a-z].*")
                                && mdp.matches(".*[0-9].*")
                                && mdp.matches(".*[^a-zA-Z0-9].*");
        }

        private boolean emailValide(String email) {
                return email != null
                                && Pattern.matches(
                                                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                                                email);
        }

        private String genererToken() {
                return UUID.randomUUID().toString();
        }

        // ----------------------------------------------------------------
        // US1 : INSCRIPTION
        // ----------------------------------------------------------------

        @PostMapping("/register")
        public ResponseEntity<?> register(
                        @RequestBody RegisterRequest request) {

                if (request.getNom() == null || request.getNom().isBlank()
                                || request.getPrenom() == null
                                || request.getPrenom().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le nom et le prénom sont obligatoires.");
                }

                if (!emailValide(request.getEmail())) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Veuillez saisir une adresse email valide.");
                }

                if (!motDePasseValide(request.getMotDePasse())) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le mot de passe doit contenir 8 à 12 caractères, "
                                                        + "une majuscule, une minuscule, un chiffre "
                                                        + "et un symbole.");
                }

                if (request.getNumTel() == null
                                || !request.getNumTel().matches("[0-9]{8}")) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le numéro de téléphone doit contenir 8 chiffres.");
                }

                String email = request.getEmail().trim().toLowerCase();

                if (clientRepository.existsByEmail(email)) {
                        return erreur(HttpStatus.CONFLICT,
                                        "Cette adresse email est déjà utilisée.");
                }

                if (clientRepository.existsByNumTel(request.getNumTel())) {
                        return erreur(HttpStatus.CONFLICT,
                                        "Ce numéro de téléphone est déjà utilisé.");
                }

                if (request.getDateNaissance() == null) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "La date de naissance est obligatoire.");
                }

                // Calcul de l'âge à partir de la date de naissance
                int age = Period.between(request.getDateNaissance(), LocalDate.now()).getYears();
                if (age < 18 || age > 100) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Vous devez avoir entre 18 et 100 ans pour vous inscrire.");
                }

                if (request.getSexe() == null) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Veuillez choisir le sexe.");
                }

                Client.Sexe sexe;
                try {
                        sexe = Client.Sexe.valueOf(
                                        request.getSexe().trim().toUpperCase());
                } catch (IllegalArgumentException e) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le sexe doit être HOMME ou FEMME.");
                }

                BigDecimal poids = request.getPoids();
                BigDecimal taille = request.getTaille();

                if (poids == null
                                || poids.compareTo(new BigDecimal("20")) < 0
                                || poids.compareTo(new BigDecimal("350")) > 0) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le poids doit être compris entre 20 et 350 kg.");
                }

                if (taille == null
                                || taille.compareTo(new BigDecimal("0.80")) < 0
                                || taille.compareTo(new BigDecimal("2.50")) > 0) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "La taille doit être comprise entre 0,80 et 2,50 m.");
                }

                if (request.getObjectif() == null
                                || request.getObjectif().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Veuillez choisir un objectif.");
                }

                Client.Objectif objectif;
                try {
                        objectif = Client.Objectif.valueOf(
                                        request.getObjectif().trim().toLowerCase());
                } catch (IllegalArgumentException e) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Objectif invalide. Choisissez un objectif proposé.");
                }

                // Création du client
                Client client = new Client();
                client.setNom(request.getNom().trim());
                client.setPrenom(request.getPrenom().trim());
                client.setEmail(email);
                client.setNumTel(request.getNumTel());
                client.setMotDePasse(
                                passwordEncoder.encode(request.getMotDePasse()));
                client.setDateNaissance(request.getDateNaissance());
                client.setSexe(sexe);
                client.setPoids(poids);
                client.setTaille(taille);
                client.setObjectif(objectif);
                client.setDateCreation(LocalDateTime.now());
                client.setEmailVerifie(false);

                // Génération du token de vérification d'email (US3)
                String token = genererToken();
                client.setTokenVerification(token);
                client.setTokenVerificationExpiration(
                                LocalDateTime.now().plusHours(24));

                Client saved = clientRepository.save(client);

                // Enregistrement initial dans l'historique (force=true car c'est
                // la première entrée — pas de valeur précédente à comparer)
                historiqueService.enregistrerPoids(saved, poids, true);
                historiqueService.enregistrerObjectif(saved, objectif, true);

                // Envoi de l'email de vérification (US3)
                try {
                        emailService.envoyerEmailVerification(email, token);
                } catch (Exception e) {
                        log.error("Échec envoi email vérification (inscription) à {} : {}", email, e.getMessage());
                }

                return ResponseEntity.status(HttpStatus.CREATED).body(
                                Map.of(
                                                "message", "Inscription réussie. Bienvenue "
                                                                + saved.getPrenom()
                                                                + " ! Un email de vérification a été "
                                                                + "envoyé à " + saved.getEmail() + ".",
                                                "id", saved.getId(),
                                                "email", saved.getEmail(),
                                                "emailVerifie", false));
        }

        // ----------------------------------------------------------------
        // US1 : CONNEXION CLASSIQUE
        // ----------------------------------------------------------------

        @PostMapping("/login")
        public ResponseEntity<?> login(
                        @RequestBody LoginRequest request, HttpSession session) {

                if (request.getEmail() == null
                                || request.getEmail().isBlank()
                                || request.getMotDePasse() == null
                                || request.getMotDePasse().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Veuillez saisir votre email et votre mot de passe.");
                }

                String email = request.getEmail().trim().toLowerCase();

                return clientRepository.findByEmail(email)
                                .filter(client -> passwordEncoder.matches(
                                                request.getMotDePasse(),
                                                client.getMotDePasse()))
                                .<ResponseEntity<?>>map(client -> {

                                        session.setAttribute("clientId", client.getId());

                                        Map<String, Object> body = new HashMap<>();
                                        body.put("message", "Connexion réussie.");
                                        body.put("id", client.getId());
                                        body.put("nom", client.getNom());
                                        body.put("prenom", client.getPrenom());
                                        body.put("email", client.getEmail());
                                        body.put("objectif",
                                                        client.getObjectif() != null
                                                                        ? client.getObjectif().name()
                                                                        : null);
                                        body.put("emailVerifie",
                                                        client.getEmailVerifie());

                                        return ResponseEntity.ok(body);
                                })
                                .orElseGet(() -> erreur(
                                                HttpStatus.UNAUTHORIZED,
                                                "Email ou mot de passe incorrect."));
        }

        // ----------------------------------------------------------------
        // US1 : CONNEXION GOOGLE
        // ----------------------------------------------------------------

        @PostMapping("/google")
        public ResponseEntity<?> googleLogin(
                        @RequestBody GoogleLoginRequest request,
                        HttpSession session) {

                if (request.getIdToken() == null
                                || request.getIdToken().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le jeton Google est obligatoire.");
                }

                // Vérification du jeton ID Google auprès des serveurs Google
                Map<String, String> googleInfo = verifierGoogleToken(request.getIdToken());

                if (googleInfo == null) {
                        return erreur(HttpStatus.UNAUTHORIZED,
                                        "Jeton Google invalide ou expiré.");
                }

                String googleId = googleInfo.get("sub");
                String email = googleInfo.get("email");
                String prenom = googleInfo.get("given_name");
                String nomFamille = googleInfo.get("family_name");

                if (googleId == null || email == null) {
                        return erreur(HttpStatus.UNAUTHORIZED,
                                        "Impossible de récupérer les informations Google.");
                }

                email = email.trim().toLowerCase();

                // 1. Le client existe-t-il déjà avec cet identifiant Google ?
                Client client = clientRepository.findByGoogleId(googleId)
                                .orElse(null);

                boolean nouveau = false;

                if (client == null) {
                        // 2. Sinon, un client avec cet email existe-t-il ?
                        client = clientRepository.findByEmail(email).orElse(null);

                        if (client == null) {
                                // 3. Nouveau client Google : création du compte
                                // (profil incomplet — l'app Android doit proposer
                                // la complétion via l'écran profil : nouveau=true)
                                client = new Client();
                                client.setNom(nomFamille != null ? nomFamille : "");
                                client.setPrenom(prenom != null ? prenom : "");
                                client.setEmail(email);
                                // Mot de passe aléatoire : connexion uniquement via Google
                                client.setMotDePasse(
                                                passwordEncoder.encode(UUID.randomUUID().toString()));
                                client.setDateCreation(LocalDateTime.now());
                                client.setEmailVerifie(true);
                                client.setGoogleId(googleId);
                                client = clientRepository.save(client);
                                nouveau = true;
                        } else {
                                // Lier le compte Google au compte existant
                                client.setGoogleId(googleId);
                                client.setEmailVerifie(true);
                                client = clientRepository.save(client);
                        }
                }

                session.setAttribute("clientId", client.getId());

                String message = nouveau
                                ? "Inscription réussie. Bienvenue "
                                                + client.getPrenom() + " !"
                                : "Connexion réussie.";

                Map<String, Object> body = new HashMap<>();
                body.put("message", message);
                body.put("id", client.getId());
                body.put("nom", client.getNom());
                body.put("prenom", client.getPrenom());
                body.put("email", client.getEmail());
                body.put("objectif",
                                client.getObjectif() != null
                                                ? client.getObjectif().name()
                                                : null);
                body.put("emailVerifie", client.getEmailVerifie());
                body.put("nouveau", nouveau);

                return ResponseEntity.ok(body);
        }

        /**
         * Vérifie le jeton ID Google via l'API tokeninfo de Google.
         * Retourne les informations de l'utilisateur ou null si invalide.
         */
        private Map<String, String> verifierGoogleToken(String idToken) {
                try {
                        HttpClient httpClient = HttpClient.newHttpClient();
                        HttpRequest httpRequest = HttpRequest.newBuilder()
                                        .uri(URI.create(
                                                        "https://oauth2.googleapis.com/tokeninfo"
                                                                        + "?id_token=" + idToken))
                                        .timeout(Duration.ofSeconds(10))
                                        .GET()
                                        .build();

                        HttpResponse<String> response = httpClient.send(
                                        httpRequest, HttpResponse.BodyHandlers.ofString());

                        if (response.statusCode() != 200) {
                                return null;
                        }

                        ObjectMapper mapper = new ObjectMapper();
                        Map<String, String> info = mapper.readValue(
                                        response.body(),
                                        new TypeReference<Map<String, String>>() {
                                        });

                        // Vérifier que l'audience correspond à l'un des client IDs autorisés
                        // (Android client ID ou Web client ID)
                        String aud = info.get("aud");
                        boolean audValide = (googleClientId.isBlank() && googleWebClientId.isBlank())
                                        || googleClientId.equals(aud)
                                        || (!googleWebClientId.isBlank() && googleWebClientId.equals(aud));
                        if (!audValide) {
                                return null;
                        }

                        // Vérifier que l'email est vérifié par Google
                        if (!"true".equals(info.get("email_verified"))) {
                                return null;
                        }

                        return info;
                } catch (Exception e) {
                        return null;
                }
        }

        // ----------------------------------------------------------------
        // US1 : DÉCONNEXION
        // ----------------------------------------------------------------

        @PostMapping("/logout")
        public ResponseEntity<?> logout(HttpSession session) {
                session.invalidate();
                return ResponseEntity.ok(
                                Map.of("message", "Déconnexion réussie."));
        }

        // ----------------------------------------------------------------
        // US3 : VÉRIFICATION DE L'EMAIL À L'INSCRIPTION
        // ----------------------------------------------------------------

        @PostMapping("/verify-email")
        public ResponseEntity<?> verifyEmail(
                        @RequestBody VerifyEmailRequest request) {

                return traiterVerificationEmail(request.getToken());
        }

        @GetMapping("/verify-email")
        public ResponseEntity<?> verifyEmailGet(
                        @RequestParam String token) {

                return traiterVerificationEmail(token);
        }

        private ResponseEntity<?> traiterVerificationEmail(String token) {

                if (token == null || token.isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le token est obligatoire.");
                }

                Client client = clientRepository
                                .findByTokenVerification(token).orElse(null);

                if (client == null) {
                        return erreur(HttpStatus.NOT_FOUND,
                                        "Token de vérification invalide.");
                }

                if (client.getTokenVerificationExpiration() != null
                                && client.getTokenVerificationExpiration()
                                                .isBefore(LocalDateTime.now())) {
                        return erreur(HttpStatus.GONE,
                                        "Le token de vérification a expiré.");
                }

                client.setEmailVerifie(true);
                client.setTokenVerification(null);
                client.setTokenVerificationExpiration(null);
                clientRepository.save(client);

                return ResponseEntity.ok(Map.of(
                                "message", "Votre adresse email a été vérifiée "
                                                + "avec succès."));
        }

        @PostMapping("/resend-verification")
        public ResponseEntity<?> resendVerification(
                        @RequestBody Map<String, String> request) {

                String email = request.get("email");
                if (email == null || email.isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "L'email est obligatoire.");
                }

                email = email.trim().toLowerCase();

                Client client = clientRepository.findByEmail(email).orElse(null);

                // Pour des raisons de sécurité, on renvoie toujours le même
                // message même si l'email n'existe pas
                if (client == null || client.getEmailVerifie()) {
                        return ResponseEntity.ok(Map.of(
                                        "message", "Si cette adresse email existe et "
                                                        + "n'est pas encore vérifiée, un nouvel "
                                                        + "email de vérification a été envoyé."));
                }

                String token = genererToken();
                client.setTokenVerification(token);
                client.setTokenVerificationExpiration(
                                LocalDateTime.now().plusHours(24));
                clientRepository.save(client);

                try {
                        emailService.envoyerEmailVerification(email, token);
                } catch (Exception e) {
                        log.error("Échec envoi email vérification (renvoi) à {} : {}", email, e.getMessage());
                }

                return ResponseEntity.ok(Map.of(
                                "message", "Si cette adresse email existe et "
                                                + "n'est pas encore vérifiée, un nouvel "
                                                + "email de vérification a été envoyé."));
        }

        // ----------------------------------------------------------------
        // US2 : MOT DE PASSE OUBLIÉ
        // ----------------------------------------------------------------

        @PostMapping("/forgot-password")
        public ResponseEntity<?> forgotPassword(
                        @RequestBody ForgotPasswordRequest request) {

                if (!emailValide(request.getEmail())) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Veuillez saisir une adresse email valide.");
                }

                String email = request.getEmail().trim().toLowerCase();

                Client client = clientRepository.findByEmail(email).orElse(null);

                // Pour des raisons de sécurité, on renvoie toujours le même
                // message, que l'email existe ou non
                if (client != null) {
                        String token = genererToken();
                        client.setResetToken(token);
                        client.setResetTokenExpiration(
                                        LocalDateTime.now().plusMinutes(15));
                        clientRepository.save(client);

                        try {
                                emailService.envoyerEmailResetPassword(email, token);
                        } catch (Exception e) {
                                log.error("Échec envoi email reset password à {} : {}", email, e.getMessage());
                        }
                }

                return ResponseEntity.ok(Map.of(
                                "message", "Si cette adresse email est associée à un "
                                                + "compte, un email de réinitialisation a été "
                                                + "envoyé."));
        }

        // ----------------------------------------------------------------
        // REDIRECTION DEEP LINK : ouvre l'app Android depuis un email
        // ----------------------------------------------------------------

        /**
         * GET /api/auth/open-app?token=xxx
         * Redirige vers le deep link nutritionapp:// pour ouvrir
         * directement l'écran de réinitialisation dans l'application Android.
         * C'est ce lien qui est envoyé dans l'email (http:// → cliquable dans Gmail).
         */
        @GetMapping("/open-app")
        public ResponseEntity<Void> openApp(@RequestParam String token) {
                return ResponseEntity.status(302)
                                .header("Location",
                                                "nutritionapp://reset-password?token=" + token)
                                .build();
        }

        // ----------------------------------------------------------------
        // US2 : VÉRIFICATION DU TOKEN (optionnel, conservé pour compatibilité)
        // ----------------------------------------------------------------

        /**
         * GET /reset-password?token=xxx
         * Vérifie la validité du token avant que l'utilisateur
         * ne saisisse son nouveau mot de passe (utile pour les
         * liens cliqués depuis l'email).
         */
        @GetMapping("/reset-password")
        public ResponseEntity<?> resetPasswordGet(
                        @RequestParam String token) {

                Client client = clientRepository
                                .findByResetToken(token).orElse(null);

                if (client == null) {
                        return erreur(HttpStatus.NOT_FOUND,
                                        "Token de réinitialisation invalide.");
                }

                if (client.getResetTokenExpiration() != null
                                && client.getResetTokenExpiration()
                                                .isBefore(LocalDateTime.now())) {
                        return erreur(HttpStatus.GONE,
                                        "Le token de réinitialisation a expiré.");
                }

                return ResponseEntity.ok(Map.of(
                                "message", "Token valide. Vous pouvez définir "
                                                + "votre nouveau mot de passe.",
                                "tokenValide", true));
        }

        @PostMapping("/reset-password")
        public ResponseEntity<?> resetPassword(
                        @RequestBody ResetPasswordRequest request) {

                if (request.getToken() == null
                                || request.getToken().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le token est obligatoire.");
                }

                if (!motDePasseValide(request.getNouveauMotDePasse())) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le mot de passe doit contenir 8 à 12 caractères, "
                                                        + "une majuscule, une minuscule, un chiffre "
                                                        + "et un symbole.");
                }

                Client client = clientRepository
                                .findByResetToken(request.getToken()).orElse(null);

                if (client == null) {
                        return erreur(HttpStatus.NOT_FOUND,
                                        "Token de réinitialisation invalide.");
                }

                if (client.getResetTokenExpiration() != null
                                && client.getResetTokenExpiration()
                                                .isBefore(LocalDateTime.now())) {
                        return erreur(HttpStatus.GONE,
                                        "Le token de réinitialisation a expiré.");
                }

                client.setMotDePasse(
                                passwordEncoder.encode(request.getNouveauMotDePasse()));
                client.setResetToken(null);
                client.setResetTokenExpiration(null);
                clientRepository.save(client);

                return ResponseEntity.ok(Map.of(
                                "message", "Votre mot de passe a été réinitialisé "
                                                + "avec succès."));
        }

        // ----------------------------------------------------------------
        // US3 : CHANGEMENT D'ADRESSE EMAIL AVEC CONFIRMATION
        // ----------------------------------------------------------------

        @PostMapping("/change-email")
        public ResponseEntity<?> changeEmail(
                        @RequestBody ChangeEmailRequest request,
                        HttpSession session) {

                Integer clientId = (Integer) session.getAttribute("clientId");
                if (clientId == null) {
                        return erreur(HttpStatus.UNAUTHORIZED,
                                        "Veuillez vous connecter.");
                }

                Client client = clientRepository.findById(clientId).orElse(null);
                if (client == null) {
                        session.invalidate();
                        return erreur(HttpStatus.NOT_FOUND,
                                        "Compte introuvable.");
                }

                if (!emailValide(request.getNouvelEmail())) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Veuillez saisir une adresse email valide.");
                }

                if (request.getMotDePasse() == null
                                || request.getMotDePasse().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le mot de passe est obligatoire.");
                }

                if (!passwordEncoder.matches(request.getMotDePasse(),
                                client.getMotDePasse())) {
                        return erreur(HttpStatus.UNAUTHORIZED,
                                        "Mot de passe incorrect.");
                }

                String nouvelEmail = request.getNouvelEmail().trim().toLowerCase();

                // Vérifier que le nouvel email n'est pas déjà utilisé
                if (clientRepository.existsByEmail(nouvelEmail)) {
                        return erreur(HttpStatus.CONFLICT,
                                        "Cette adresse email est déjà utilisée.");
                }

                // Vérifier que ce n'est pas le même email actuel
                if (nouvelEmail.equals(client.getEmail())) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "C'est déjà votre adresse email actuelle.");
                }

                // Générer un token de vérification et stocker le nouvel email
                String token = genererToken();
                client.setNouvelEmail(nouvelEmail);
                client.setTokenVerification(token);
                client.setTokenVerificationExpiration(
                                LocalDateTime.now().plusHours(24));
                clientRepository.save(client);

                // Envoyer l'email de confirmation à la NOUVELLE adresse
                try {
                        emailService.envoyerEmailChangementEmail(nouvelEmail, token);
                } catch (Exception e) {
                        // Ne pas bloquer mais informer l'utilisateur
                        return erreur(HttpStatus.INTERNAL_SERVER_ERROR,
                                        "Impossible d'envoyer l'email de confirmation. "
                                                        + "Veuillez réessayer.");
                }

                return ResponseEntity.ok(Map.of(
                                "message", "Un email de confirmation a été envoyé à "
                                                + nouvelEmail + ". Veuillez confirmer votre "
                                                + "nouvelle adresse."));
        }

        @PostMapping("/verify-new-email")
        public ResponseEntity<?> verifyNewEmail(
                        @RequestBody VerifyEmailRequest request) {

                return traiterVerificationNouvelEmail(request.getToken());
        }

        @GetMapping("/verify-new-email")
        public ResponseEntity<?> verifyNewEmailGet(
                        @RequestParam String token) {

                return traiterVerificationNouvelEmail(token);
        }

        private ResponseEntity<?> traiterVerificationNouvelEmail(String token) {

                if (token == null || token.isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le token est obligatoire.");
                }

                Client client = clientRepository
                                .findByTokenVerification(token).orElse(null);

                if (client == null) {
                        return erreur(HttpStatus.NOT_FOUND,
                                        "Token de vérification invalide.");
                }

                if (client.getNouvelEmail() == null
                                || client.getNouvelEmail().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Aucun changement d'email en cours.");
                }

                if (client.getTokenVerificationExpiration() != null
                                && client.getTokenVerificationExpiration()
                                                .isBefore(LocalDateTime.now())) {
                        return erreur(HttpStatus.GONE,
                                        "Le token de vérification a expiré.");
                }

                // Vérifier que le nouvel email n'a pas été pris entre-temps
                if (clientRepository.existsByEmail(client.getNouvelEmail())) {
                        return erreur(HttpStatus.CONFLICT,
                                        "Cette adresse email est déjà utilisée.");
                }

                // Appliquer le changement d'email
                client.setEmail(client.getNouvelEmail());
                client.setNouvelEmail(null);
                client.setTokenVerification(null);
                client.setTokenVerificationExpiration(null);
                client.setEmailVerifie(true);
                clientRepository.save(client);

                return ResponseEntity.ok(Map.of(
                                "message", "Votre adresse email a été modifiée "
                                                + "avec succès."));
        }

        // ----------------------------------------------------------------
        // US4 : SUPPRESSION SÉCURISÉE DU COMPTE
        // ----------------------------------------------------------------

        @DeleteMapping("/account")
        public ResponseEntity<?> deleteAccount(
                        @RequestBody DeleteAccountRequest request,
                        HttpSession session) {

                Integer clientId = (Integer) session.getAttribute("clientId");
                if (clientId == null) {
                        return erreur(HttpStatus.UNAUTHORIZED,
                                        "Veuillez vous connecter.");
                }

                Client client = clientRepository.findById(clientId).orElse(null);
                if (client == null) {
                        session.invalidate();
                        return erreur(HttpStatus.NOT_FOUND,
                                        "Compte introuvable.");
                }

                // Confirmation par mot de passe
                if (request.getMotDePasse() == null
                                || request.getMotDePasse().isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST,
                                        "Le mot de passe est obligatoire pour supprimer "
                                                        + "votre compte.");
                }

                if (!passwordEncoder.matches(request.getMotDePasse(),
                                client.getMotDePasse())) {
                        return erreur(HttpStatus.UNAUTHORIZED,
                                        "Mot de passe incorrect.");
                }

                // Archivage du compte (les données restent accessibles
                // au nutritionniste / coach) puis invalidation de la session
                clientService.archiverCompte(client);
                session.invalidate();

                return ResponseEntity.ok(Map.of(
                                "message", "Votre compte a été supprimé avec succès."));
        }

        // ----------------------------------------------------------------
        // ENREGISTREMENT TOKEN FCM (notifications push Android)
        // ----------------------------------------------------------------

        /**
         * POST /api/auth/fcm-token
         * Enregistre ou met à jour le token FCM de l'appareil Android du client.
         * À appeler depuis l'app Android après chaque connexion et à chaque
         * renouvellement du token par Firebase.
         *
         * Body : { "fcmToken": "xxx" }
         */
        @PostMapping("/fcm-token")
        public ResponseEntity<?> enregistrerFcmToken(
                        @RequestBody Map<String, String> body,
                        HttpSession session) {

                Integer clientId = (Integer) session.getAttribute("clientId");
                if (clientId == null) {
                        return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
                }

                String fcmToken = body.get("fcmToken");
                if (fcmToken == null || fcmToken.isBlank()) {
                        return erreur(HttpStatus.BAD_REQUEST, "Le token FCM est obligatoire.");
                }

                Client client = clientRepository.findById(clientId).orElse(null);
                if (client == null) {
                        return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
                }

                client.setFcmToken(fcmToken.trim());
                clientRepository.save(client);

                log.info("[FCM] Token enregistré pour clientId={}", clientId);
                return ResponseEntity.ok(Map.of("message", "Token FCM enregistré."));
        }

        // ----------------------------------------------------------------
        // MÉTHODE UTILITAIRE
        // ----------------------------------------------------------------

        private ResponseEntity<Map<String, String>> erreur(
                        HttpStatus statut, String message) {
                return ResponseEntity.status(statut)
                                .body(Map.of("message", message));
        }
}
