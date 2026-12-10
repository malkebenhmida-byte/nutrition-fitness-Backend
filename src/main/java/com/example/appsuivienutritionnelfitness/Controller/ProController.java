package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import com.example.appsuivienutritionnelfitness.Repository.ProfessionnelRepository;
import com.example.appsuivienutritionnelfitness.Service.EmailService;
import com.example.appsuivienutritionnelfitness.Service.HistoriqueService;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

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
    private final HistoriqueService historiqueService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${app.url:http://localhost:8081}")
    private String appUrl;

    @Value("${app.google.web-client-id:}")
    private String googleWebClientId;

    @Value("${app.google.client-id:}")
    private String googleClientId;

    public ProController(ProfessionnelRepository proRepository,
            ClientRepository clientRepository,
            EmailService emailService,
            HistoriqueService historiqueService) {
        this.proRepository = proRepository;
        this.clientRepository = clientRepository;
        this.emailService = emailService;
        this.historiqueService = historiqueService;
    }

    // ----------------------------------------------------------------
    // VALIDATION HELPERS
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
    // US26 : INSCRIPTION DU PROFESSIONNEL
    // ----------------------------------------------------------------

    @PostMapping(value = "/register", consumes = "multipart/form-data")
    public ResponseEntity<?> register(
            @RequestParam("nom") String nom,
            @RequestParam("prenom") String prenom,
            @RequestParam("email") String email,
            @RequestParam("motDePasse") String motDePasse,
            @RequestParam("numTel") String numTel,
            @RequestParam("type") String type,
            @RequestParam("sexe") String sexe,
            @RequestParam("cv") MultipartFile cv) {

        // --- Validations ---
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

        // Validation sexe
        if (sexe == null || sexe.isBlank() ||
                (!sexe.equalsIgnoreCase("HOMME") && !sexe.equalsIgnoreCase("FEMME"))) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Veuillez choisir votre sexe (HOMME ou FEMME).");
        }

        // Validation du CV PDF
        if (cv == null || cv.isEmpty()) {
            return erreur(HttpStatus.BAD_REQUEST, "Veuillez insérer votre CV (PDF).");
        }

        String contentType = cv.getContentType();
        if (!"application/pdf".equals(contentType)) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le CV doit être au format PDF.");
        }

        if (cv.getSize() > 5 * 1024 * 1024) { // 5 Mo max
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le CV ne doit pas dépasser 5 Mo.");
        }

        String emailNormalise = email.trim().toLowerCase();

        if (proRepository.existsByEmail(emailNormalise)) {
            return erreur(HttpStatus.CONFLICT, "Cette adresse email est déjà utilisée.");
        }

        // --- Sauvegarde du fichier CV ---
        String nomFichierCv;
        try {
            // Chemin absolu basé sur le répertoire de travail du serveur
            Path dossierCv = Paths.get(System.getProperty("user.dir"), "uploads", "cv");
            Files.createDirectories(dossierCv);

            // Nom unique : UUID + nom original nettoyé (max 200 chars au total)
            String nomOriginal = cv.getOriginalFilename() != null
                    ? cv.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_")
                    : "cv.pdf";
            nomFichierCv = UUID.randomUUID() + "_" + nomOriginal;

            Path destination = dossierCv.resolve(nomFichierCv);
            Files.copy(cv.getInputStream(), destination,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Erreur sauvegarde CV : {}", e.getMessage());
            return erreur(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erreur lors de la sauvegarde du CV. Veuillez réessayer.");
        }

        // --- Création du professionnel ---
        Professionnel pro = new Professionnel();
        pro.setNom(nom.trim());
        pro.setPrenom(prenom.trim());
        pro.setEmail(emailNormalise);
        pro.setMotDePasse(passwordEncoder.encode(motDePasse));
        pro.setNumTel(numTel);
        pro.setType(type);
        pro.setSexe(sexe.toUpperCase());
        pro.setNumeroProfessionnel(nomFichierCv); // stocke le nom du fichier CV
        pro.setActif(false); // activé après validation admin
        pro.setDateCreation(LocalDateTime.now());

        proRepository.save(pro);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Compte créé avec succès. Votre compte sera activé après validation.",
                "email", emailNormalise,
                "actif", false));
    }

    // ----------------------------------------------------------------
    // US26 : CONNEXION DU PROFESSIONNEL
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
        body.put("sexe", pro.getSexe());
        body.put("actif", true);
        return ResponseEntity.ok(body);
    }

    // ----------------------------------------------------------------
    // US26 : DÉCONNEXION
    // ----------------------------------------------------------------

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Déconnexion réussie."));
    }

    // ----------------------------------------------------------------
    // CONNEXION GOOGLE — professionnels (connexion uniquement)
    // ----------------------------------------------------------------

    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(@RequestBody Map<String, String> request,
            HttpSession session) {

        String idToken = request.get("idToken");
        if (idToken == null || idToken.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le jeton Google est obligatoire.");
        }

        log.info("[Google Pro] Token reçu, longueur={}", idToken.length());

        Map<String, String> googleInfo = verifierGoogleToken(idToken);
        if (googleInfo == null) {
            log.warn("[Google Pro] Token invalide ou expiré");
            return erreur(HttpStatus.UNAUTHORIZED, "Jeton Google invalide ou expiré.");
        }

        String email = googleInfo.get("email");
        log.info("[Google Pro] Email extrait du token : {}", email);

        if (email == null) {
            return erreur(HttpStatus.UNAUTHORIZED,
                    "Impossible de récupérer l'email depuis Google.");
        }
        email = email.trim().toLowerCase();

        Professionnel pro = proRepository.findByEmail(email).orElse(null);
        if (pro == null) {
            log.warn("[Google Pro] Aucun pro trouvé pour email={}", email);
            return erreur(HttpStatus.NOT_FOUND,
                    "Aucun compte professionnel trouvé pour cet email Google. "
                    + "Veuillez vous inscrire d'abord.");
        }

        log.info("[Google Pro] Pro trouvé : {} {} actif={}", pro.getPrenom(), pro.getNom(), pro.getActif());

        if (!pro.getActif()) {
            Map<String, Object> body = new HashMap<>();
            body.put("message",
                    "Votre compte est en attente de validation par un administrateur.");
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
        body.put("sexe", pro.getSexe());
        body.put("actif", true);
        return ResponseEntity.ok(body);
    }

    private Map<String, String> verifierGoogleToken(String idToken) {
        try {
            HttpClient httpClient = HttpClient.newHttpClient();
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + idToken))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest, HttpResponse.BodyHandlers.ofString());

            log.info("[Google Pro] tokeninfo status={} body={}", response.statusCode(), response.body());

            if (response.statusCode() != 200) return null;

            ObjectMapper mapper = new ObjectMapper();
            Map<String, String> info = mapper.readValue(
                    response.body(), new TypeReference<Map<String, String>>() {});

            String aud = info.get("aud");
            log.info("[Google Pro] aud={} | webClientId={} | androidClientId={}",
                    aud, googleWebClientId, googleClientId);

            boolean audValide = (googleWebClientId.isBlank() && googleClientId.isBlank())
                    || (!googleWebClientId.isBlank() && googleWebClientId.equals(aud))
                    || (!googleClientId.isBlank() && googleClientId.equals(aud));
            if (!audValide) {
                log.warn("[Google Pro] Audience invalide : aud={}", aud);
                return null;
            }

            if (!"true".equals(info.get("email_verified"))) {
                log.warn("[Google Pro] Email non vérifié");
                return null;
            }

            return info;
        } catch (Exception e) {
            log.error("[Google Pro] Erreur vérification token : {}", e.getMessage());
            return null;
        }
    }

    // ----------------------------------------------------------------
    // US26 : MOT DE PASSE OUBLIÉ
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
                "message", "Un lien de réinitialisation a été envoyé à " + emailNormalise + "."));
    }

    // ----------------------------------------------------------------
    // US26 : RÉINITIALISATION DU MOT DE PASSE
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
                "message", "Mot de passe réinitialisé avec succès."));
    }

    // ----------------------------------------------------------------
    // US27 : LISTE DES CLIENTS DU PROFESSIONNEL
    // ----------------------------------------------------------------

    @GetMapping("/clients")
    public ResponseEntity<?> mesClients(HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        // Pour l'instant retourne tous les clients (à filtrer par relation pro↔client à
        // Sprint 3)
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
    // US29 : DONNÉES D'UN CLIENT SPÉCIFIQUE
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
    // US29 : HISTORIQUE DU POIDS — données réelles
    // ----------------------------------------------------------------

    /**
     * GET /api/pro/clients/{clientId}/poids?jours=30
     * Retourne les mesures de poids réelles d'un client sur les N derniers jours.
     * Si jours=0, retourne tout l'historique.
     */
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

        java.util.List<Map<String, Object>> historique = jours > 0
                ? historiqueService.getHistoriquePoidsParPeriode(clientId, jours)
                : historiqueService.getHistoriquePoids(clientId);

        return ResponseEntity.ok(Map.of(
                "clientId", clientId,
                "nom", client.getNom(),
                "prenom", client.getPrenom(),
                "poidsActuel", client.getPoids(),
                "objectif", client.getObjectif() != null
                        ? client.getObjectif().name()
                        : null,
                "historique", historique));
    }

    // ----------------------------------------------------------------
    // US29 : HISTORIQUE DES OBJECTIFS
    // ----------------------------------------------------------------

    /**
     * GET /api/pro/clients/{clientId}/objectifs
     * Retourne l'historique complet des changements d'objectif d'un client.
     */
    @GetMapping("/clients/{clientId}/objectifs")
    public ResponseEntity<?> getObjectifHistorique(@PathVariable Integer clientId,
            HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        return ResponseEntity.ok(Map.of(
                "clientId", clientId,
                "nom", client.getNom(),
                "prenom", client.getPrenom(),
                "historique", historiqueService.getHistoriqueObjectif(clientId)));
    }

    // ----------------------------------------------------------------
    // US29 : STATISTIQUES COMPLÈTES D'UN CLIENT
    // ----------------------------------------------------------------

    /**
     * GET /api/pro/clients/{clientId}/statistiques
     * Retourne les statistiques calculées (variation poids, progression
     * objectif, nombre de changements d'objectif, etc.).
     */
    @GetMapping("/clients/{clientId}/statistiques")
    public ResponseEntity<?> getStatistiques(@PathVariable Integer clientId,
            HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        Map<String, Object> stats = historiqueService.getStatistiques(client);
        stats.put("clientId", clientId);
        stats.put("nom", client.getNom());
        stats.put("prenom", client.getPrenom());
        stats.put("dateNaissance", client.getDateNaissance());
        stats.put("age", client.getAge());
        stats.put("taille", client.getTaille());
        stats.put("sexe", client.getSexe() != null ? client.getSexe().name() : null);

        return ResponseEntity.ok(stats);
    }
}