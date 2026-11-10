package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Entity.Exercice;
import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Entity.Seance;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import com.example.appsuivienutritionnelfitness.Repository.ExerciceRepository;
import com.example.appsuivienutritionnelfitness.Repository.ProfessionnelRepository;
import com.example.appsuivienutritionnelfitness.Repository.SeanceRepository;
import com.example.appsuivienutritionnelfitness.Service.EmailService;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Endpoints pour la gestion des séances sportives (espace professionnel).
 * Préfixe : /api/pro — nécessite une session pro active.
 *
 * US30 — Partie sport — Balloumi Safa
 */
@RestController
@RequestMapping("/api/pro")
public class SeanceController {

    private static final Logger log = LoggerFactory.getLogger(SeanceController.class);

    private final SeanceRepository seanceRepository;
    private final ExerciceRepository exerciceRepository;
    private final ClientRepository clientRepository;
    private final ProfessionnelRepository proRepository;
    private final EmailService emailService;

    public SeanceController(SeanceRepository seanceRepository,
            ExerciceRepository exerciceRepository,
            ClientRepository clientRepository,
            ProfessionnelRepository proRepository,
            EmailService emailService) {
        this.seanceRepository = seanceRepository;
        this.exerciceRepository = exerciceRepository;
        this.clientRepository = clientRepository;
        this.proRepository = proRepository;
        this.emailService = emailService;
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("message", msg));
    }

    // ================================================================
    // BIBLIOTHÈQUE D'EXERCICES
    // ================================================================

    /**
     * GET /api/pro/exercices
     * Params optionnels :
     * ?niveau=debutant — filtrer par niveau (debutant / intermediaire / avance)
     * ?search=squat — recherche par nom
     * Retourne la bibliothèque d'exercices (avec le nom de la photo).
     */
    @GetMapping("/exercices")
    public ResponseEntity<?> listerExercices(
            @RequestParam(required = false) String niveau,
            @RequestParam(required = false) String search,
            HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        List<Exercice> exercices;
        if (search != null && !search.isBlank()) {
            exercices = exerciceRepository.findAll().stream()
                    .filter(e -> e.getNom() != null
                            && e.getNom().toLowerCase()
                                    .contains(search.trim().toLowerCase()))
                    .collect(Collectors.toList());
        } else if (niveau != null && !niveau.isBlank()) {
            exercices = exerciceRepository.findByNiveau(niveau.trim().toLowerCase());
        } else {
            exercices = exerciceRepository.findAll();
        }

        return ResponseEntity.ok(exercices.stream()
                .map(this::exerciceToMap)
                .collect(Collectors.toList()));
    }

    /**
     * POST /api/pro/exercices
     * Crée un nouvel exercice dans la bibliothèque.
     * Permet au professionnel d'enrichir la bibliothèque sportive.
     */
    @PostMapping("/exercices")
    public ResponseEntity<?> creerExercice(@RequestBody Map<String, Object> body,
            HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        String nom = (String) body.get("nom");
        if (nom == null || nom.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le nom de l'exercice est obligatoire.");
        }
        if (exerciceRepository.existsByNom(nom.trim())) {
            return erreur(HttpStatus.CONFLICT, "Cet exercice existe déjà.");
        }

        Exercice e = new Exercice();
        e.setNom(nom.trim());
        e.setNiveau((String) body.get("niveau"));
        e.setDescription((String) body.get("description"));
        e.setMusclesCibles((String) body.get("musclesCibles"));
        e.setPositionDepart((String) body.get("positionDepart"));
        e.setEtapes((String) body.get("etapes"));
        e.setSeries(toInteger(body.get("series")));
        e.setRepetitions(toInteger(body.get("repetitions")));
        e.setDureeSecondes(toInteger(body.get("dureeSecondes")));
        e.setReposSecondes(toInteger(body.get("reposSecondes")));
        e.setDureeEstimeeMinutes(toInteger(body.get("dureeEstimeeMinutes")));
        e.setIntensite((String) body.get("intensite"));
        e.setPhoto((String) body.get("photo"));

        exerciceRepository.save(e);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Exercice créé avec succès.",
                "id", e.getId()));
    }

    /**
     * PUT /api/pro/exercices/{id}
     * Modifie un exercice existant de la bibliothèque.
     */
    @PutMapping("/exercices/{id}")
    public ResponseEntity<?> modifierExercice(@PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Exercice e = exerciceRepository.findById(id).orElse(null);
        if (e == null) {
            return erreur(HttpStatus.NOT_FOUND, "Exercice introuvable.");
        }

        if (body.containsKey("nom") && body.get("nom") != null)
            e.setNom(((String) body.get("nom")).trim());
        if (body.containsKey("niveau"))
            e.setNiveau((String) body.get("niveau"));
        if (body.containsKey("description"))
            e.setDescription((String) body.get("description"));
        if (body.containsKey("musclesCibles"))
            e.setMusclesCibles((String) body.get("musclesCibles"));
        if (body.containsKey("positionDepart"))
            e.setPositionDepart((String) body.get("positionDepart"));
        if (body.containsKey("etapes"))
            e.setEtapes((String) body.get("etapes"));
        if (body.containsKey("series"))
            e.setSeries(toInteger(body.get("series")));
        if (body.containsKey("repetitions"))
            e.setRepetitions(toInteger(body.get("repetitions")));
        if (body.containsKey("dureeSecondes"))
            e.setDureeSecondes(toInteger(body.get("dureeSecondes")));
        if (body.containsKey("reposSecondes"))
            e.setReposSecondes(toInteger(body.get("reposSecondes")));
        if (body.containsKey("dureeEstimeeMinutes"))
            e.setDureeEstimeeMinutes(toInteger(body.get("dureeEstimeeMinutes")));
        if (body.containsKey("intensite"))
            e.setIntensite((String) body.get("intensite"));
        if (body.containsKey("photo"))
            e.setPhoto((String) body.get("photo"));

        exerciceRepository.save(e);

        return ResponseEntity.ok(Map.of("message", "Exercice modifié avec succès."));
    }

    /**
     * DELETE /api/pro/exercices/{id}
     * Supprime un exercice de la bibliothèque.
     */
    @DeleteMapping("/exercices/{id}")
    public ResponseEntity<?> supprimerExercice(@PathVariable Integer id,
            HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        if (!exerciceRepository.existsById(id)) {
            return erreur(HttpStatus.NOT_FOUND, "Exercice introuvable.");
        }

        exerciceRepository.deleteById(id);

        return ResponseEntity.ok(Map.of("message", "Exercice supprimé avec succès."));
    }

    // ================================================================
    // SÉANCES SPORTIVES — LECTURE
    // ================================================================

    /**
     * GET /api/pro/clients/{clientId}/seances
     * Retourne toutes les séances sportives assignées à un client,
     * avec la liste des exercices (nom, photo, séries, répétitions...).
     */
    @GetMapping("/clients/{clientId}/seances")
    @Transactional(readOnly = true)
    public ResponseEntity<?> listerSeances(@PathVariable Integer clientId,
            HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        if (!clientRepository.existsById(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        List<Map<String, Object>> seances = seanceRepository.findByClientId(clientId)
                .stream()
                .map(this::seanceToMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(seances);
    }

    // ================================================================
    // SÉANCES SPORTIVES — CRÉATION
    // ================================================================

    /**
     * POST /api/pro/clients/{clientId}/seances
     * Body :
     * {
     * "nom": "Séance force jambes",
     * "description": "...",
     * "dureeMinutes": 45,
     * "exerciceIds": [1, 5, 11]
     * }
     *
     * Crée une séance, l'assigne au client et au professionnel connecté,
     * puis notifie le client par email.
     */
    @PostMapping("/clients/{clientId}/seances")
    @Transactional
    public ResponseEntity<?> creerSeance(@PathVariable Integer clientId,
            @RequestBody Map<String, Object> body,
            HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        Professionnel pro = proRepository.findById(proId).orElse(null);
        if (pro == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Professionnel introuvable.");
        }

        String nom = (String) body.get("nom");
        if (nom == null || nom.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le nom de la séance est obligatoire.");
        }

        Seance seance = new Seance();
        seance.setNom(nom.trim());
        seance.setDescription((String) body.get("description"));
        seance.setDureeMinutes(toInteger(body.get("dureeMinutes")));
        seance.setDateCreation(LocalDateTime.now());
        seance.setClient(client);
        seance.setProfessionnel(pro);

        // Ajout des exercices sélectionnés dans la bibliothèque
        List<Exercice> exercices = resoudreExercices(body.get("exerciceIds"));
        if (exercices.isEmpty() && body.get("exerciceIds") != null) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Aucun exercice valide sélectionné.");
        }
        seance.setExercices(exercices);

        seanceRepository.save(seance);

        // Notification du client
        notifierClient(client, seance.getNom(), "créée");

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Séance créée et assignée avec succès.",
                "id", seance.getId(),
                "nbExercices", seance.getExercices().size()));
    }

    // ================================================================
    // SÉANCES SPORTIVES — MODIFICATION
    // ================================================================

    /**
     * PUT /api/pro/clients/{clientId}/seances/{id}
     * Modifie une séance existante (nom, description, durée, exercices).
     * Met à jour la date de modification et notifie le client du changement.
     */
    @PutMapping("/clients/{clientId}/seances/{id}")
    @Transactional
    public ResponseEntity<?> modifierSeance(@PathVariable Integer clientId,
            @PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Seance seance = seanceRepository.findById(id).orElse(null);
        if (seance == null) {
            return erreur(HttpStatus.NOT_FOUND, "Séance introuvable.");
        }

        // La séance doit appartenir au client du chemin
        if (seance.getClient() == null
                || !seance.getClient().getId().equals(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Séance introuvable pour ce client.");
        }

        if (body.containsKey("nom")) {
            String nom = (String) body.get("nom");
            if (nom == null || nom.isBlank()) {
                return erreur(HttpStatus.BAD_REQUEST, "Le nom de la séance est obligatoire.");
            }
            seance.setNom(nom.trim());
        }
        if (body.containsKey("description")) {
            seance.setDescription((String) body.get("description"));
        }
        if (body.containsKey("dureeMinutes")) {
            seance.setDureeMinutes(toInteger(body.get("dureeMinutes")));
        }

        // Remplacement des exercices si fourni
        if (body.containsKey("exerciceIds")) {
            List<Exercice> exercices = resoudreExercices(body.get("exerciceIds"));
            if (exercices.isEmpty() && body.get("exerciceIds") != null) {
                return erreur(HttpStatus.BAD_REQUEST,
                        "Aucun exercice valide sélectionné.");
            }
            seance.getExercices().clear();
            seance.getExercices().addAll(exercices);
        }

        seance.setDateModification(LocalDateTime.now());
        seanceRepository.save(seance);

        // Notification du client
        notifierClient(seance.getClient(), seance.getNom(), "modifiée");

        return ResponseEntity.ok(Map.of(
                "message", "Séance modifiée avec succès. Le client a été notifié.",
                "id", seance.getId()));
    }

    // ================================================================
    // SÉANCES SPORTIVES — SUPPRESSION
    // ================================================================

    /**
     * DELETE /api/pro/clients/{clientId}/seances/{id}
     * Supprime une séance assignée à un client.
     */
    @DeleteMapping("/clients/{clientId}/seances/{id}")
    @Transactional
    public ResponseEntity<?> supprimerSeance(@PathVariable Integer clientId,
            @PathVariable Integer id,
            HttpSession session) {

        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Seance seance = seanceRepository.findById(id).orElse(null);
        if (seance == null) {
            return erreur(HttpStatus.NOT_FOUND, "Séance introuvable.");
        }

        if (seance.getClient() == null
                || !seance.getClient().getId().equals(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Séance introuvable pour ce client.");
        }

        // Détacher les exercices avant suppression (join table)
        seance.getExercices().clear();
        seanceRepository.save(seance);
        seanceRepository.delete(seance);

        return ResponseEntity.ok(Map.of("message", "Séance supprimée avec succès."));
    }

    // ================================================================
    // HELPERS
    // ================================================================

    /** Map d'un Exercice vers une réponse JSON. */
    private Map<String, Object> exerciceToMap(Exercice e) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", e.getId());
        m.put("nom", e.getNom());
        m.put("niveau", e.getNiveau());
        m.put("description", e.getDescription());
        m.put("musclesCibles", e.getMusclesCibles());
        m.put("positionDepart", e.getPositionDepart());
        m.put("etapes", e.getEtapes());
        m.put("series", e.getSeries());
        m.put("repetitions", e.getRepetitions());
        m.put("dureeSecondes", e.getDureeSecondes());
        m.put("reposSecondes", e.getReposSecondes());
        m.put("dureeEstimeeMinutes", e.getDureeEstimeeMinutes());
        m.put("intensite", e.getIntensite());
        m.put("photo", e.getPhoto());
        return m;
    }

    /** Map d'une Seance vers une réponse JSON (avec ses exercices). */
    private Map<String, Object> seanceToMap(Seance s) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", s.getId());
        m.put("nom", s.getNom());
        m.put("description", s.getDescription());
        m.put("dureeMinutes", s.getDureeMinutes());
        m.put("dateCreation", s.getDateCreation());
        m.put("dateModification", s.getDateModification());
        m.put("clientId", s.getClient() != null ? s.getClient().getId() : null);
        m.put("professionnelId",
                s.getProfessionnel() != null ? s.getProfessionnel().getId() : null);

        List<Map<String, Object>> exercices = s.getExercices().stream()
                .map(this::exerciceToMap)
                .collect(Collectors.toList());
        m.put("exercices", exercices);
        return m;
    }

    /**
     * Résout une liste d'IDs d'exercices (depuis le JSON du body) en
     * entités Exercice. Les IDs inexistants sont ignorés.
     */
    @SuppressWarnings("unchecked")
    private List<Exercice> resoudreExercices(Object exerciceIdsObj) {
        if (exerciceIdsObj == null) {
            return new ArrayList<>();
        }

        List<?> ids;
        if (exerciceIdsObj instanceof List) {
            ids = (List<?>) exerciceIdsObj;
        } else {
            return new ArrayList<>();
        }

        List<Exercice> result = new ArrayList<>();
        for (Object o : ids) {
            Integer id = toInteger(o);
            if (id == null)
                continue;
            exerciceRepository.findById(id).ifPresent(result::add);
        }
        return result;
    }

    /** Convertit un Number/String en Integer de façon sûre. */
    private Integer toInteger(Object o) {
        if (o == null)
            return null;
        if (o instanceof Number)
            return ((Number) o).intValue();
        try {
            return Integer.valueOf(o.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Envoie un email de notification au client (échec non bloquant). */
    private void notifierClient(Client client, String nomSeance, String action) {
        if (client == null || client.getEmail() == null)
            return;
        try {
            emailService.envoyerEmailModificationSeance(
                    client.getEmail(), client.getPrenom(), nomSeance, action);
        } catch (Exception e) {
            log.error("Échec envoi notification séance ({} {}) à {} : {}",
                    action, nomSeance, client.getEmail(), e.getMessage());
        }
    }
}
