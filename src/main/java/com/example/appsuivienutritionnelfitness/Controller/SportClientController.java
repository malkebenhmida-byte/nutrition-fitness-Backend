package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.ActiviteSportive;
import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Entity.Exercice;
import com.example.appsuivienutritionnelfitness.Entity.HistoriqueObjectif;
import com.example.appsuivienutritionnelfitness.Entity.HistoriquePoids;
import com.example.appsuivienutritionnelfitness.Repository.ActiviteRepository;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import com.example.appsuivienutritionnelfitness.Repository.ExerciceRepository;
import com.example.appsuivienutritionnelfitness.Repository.HistoriqueObjectifRepository;
import com.example.appsuivienutritionnelfitness.Repository.HistoriquePoidsRepository;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Espace CLIENT — suivi sportif personnel et statistiques.
 *
 * US19 : GET /api/clients/exercices → catalogue filtrable
 * US20 : POST /api/clients/activites → enregistrer une activité
 * PUT /api/clients/activites/{id} → modifier (recalcul calories)
 * DELETE /api/clients/activites/{id} → supprimer
 * US22 : GET /api/clients/activites → historique sportif filtrable
 * US37 : GET /api/clients/statistiques → données de graphiques
 * GET /api/clients/statistiques/poids → courbe de poids
 * GET /api/clients/statistiques/calories → barres calories dépensées/jour
 * US38 : GET /api/clients/historique → progrès consolidés
 * GET /api/clients/progres/comparaison → comparaison de deux périodes
 * POST /api/clients/poids → saisir une mesure de poids datée
 */
@RestController
@RequestMapping("/api/clients")
public class SportClientController {

    private final ActiviteRepository activiteRepository;
    private final ExerciceRepository exerciceRepository;
    private final ClientRepository clientRepository;
    private final HistoriquePoidsRepository poidsRepository;
    private final HistoriqueObjectifRepository objectifRepository;

    public SportClientController(ActiviteRepository activiteRepository,
            ExerciceRepository exerciceRepository,
            ClientRepository clientRepository,
            HistoriquePoidsRepository poidsRepository,
            HistoriqueObjectifRepository objectifRepository) {
        this.activiteRepository = activiteRepository;
        this.exerciceRepository = exerciceRepository;
        this.clientRepository = clientRepository;
        this.poidsRepository = poidsRepository;
        this.objectifRepository = objectifRepository;
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("message", msg));
    }

    /** MET moyens selon l'intensité déclarée (repères ACSM). */
    private static double met(ActiviteSportive.Intensite intensite) {
        return switch (intensite) {
            case FAIBLE -> 3.0;
            case MODEREE -> 5.0;
            case ELEVEE -> 8.0;
        };
    }

    /** kcal/min = MET x 3,5 x poids(kg) / 200 (formule ACSM). */
    private static BigDecimal estimerCalories(ActiviteSportive.Intensite intensite,
            BigDecimal poidsKg, int minutes) {
        double poids = poidsKg != null ? poidsKg.doubleValue() : 70.0;
        double kcal = met(intensite) * 3.5 * poids / 200.0 * minutes;
        return BigDecimal.valueOf(kcal).setScale(1, RoundingMode.HALF_UP);
    }

    // ================================================================
    // US19 — CATALOGUE D'EXERCICES CÔTÉ CLIENT
    // ================================================================

    /**
     * GET /api/clients/exercices?search=squat&niveau=debutant
     * Liste filtrable de la bibliothèque d'exercices avec dépense calorique
     * de référence pour 30 minutes à 70 kg.
     */
    @GetMapping("/exercices")
    public ResponseEntity<?> listerExercices(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String niveau,
            HttpSession session) {

        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        List<Exercice> exercices;
        boolean aSearch = search != null && !search.isBlank();
        boolean aNiveau = niveau != null && !niveau.isBlank();
        if (aSearch && aNiveau) {
            exercices = exerciceRepository.findByNomContainingIgnoreCaseAndNiveauIgnoreCase(
                    search.trim(), niveau.trim().toLowerCase());
        } else if (aSearch) {
            exercices = exerciceRepository.findByNomContainingIgnoreCase(search.trim());
        } else if (aNiveau) {
            exercices = exerciceRepository.findByNiveau(niveau.trim().toLowerCase());
        } else {
            exercices = exerciceRepository.findAllByOrderByIdAsc();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Exercice ex : exercices) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", ex.getId());
            m.put("nom", ex.getNom());
            m.put("niveau", ex.getNiveau());
            m.put("description", ex.getDescription());
            m.put("musclesCibles", ex.getMusclesCibles());
            m.put("series", ex.getSeries());
            m.put("repetitions", ex.getRepetitions());
            m.put("dureeEstimeeMinutes", ex.getDureeEstimeeMinutes());
            m.put("intensite", ex.getIntensite());
            m.put("photo", ex.getPhoto());
            // Dépense de référence : 30 min à 70 kg à l'intensité de l'exercice.
            String intensiteEx = ex.getIntensite() == null ? "moderee" : ex.getIntensite();
            ActiviteSportive.Intensite iRef;
            try {
                iRef = ActiviteSportive.Intensite.valueOf(intensiteEx.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                iRef = ActiviteSportive.Intensite.MODEREE;
            }
            m.put("kcalReference30min",
                    estimerCalories(iRef, new BigDecimal("70"), 30));
            result.add(m);
        }

        return ResponseEntity.ok(result);
    }

    // ================================================================
    // US20 — ENREGISTRER / MODIFIER / SUPPRIMER UNE ACTIVITÉ
    // ================================================================

    /**
     * POST /api/clients/activites
     * Body : { "nom"?: "...", "exerciceId"?: 3, "date"?: "2026-12-14",
     * "dureeMinutes": 45, "intensite": "MODEREE" }
     */
    @PostMapping("/activites")
    @Transactional
    public ResponseEntity<?> creerActivite(@RequestBody Map<String, Object> body,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        ActiviteSportive activite = new ActiviteSportive();
        String message = remplirActivite(activite, body, client);
        if (message != null) {
            return erreur(HttpStatus.BAD_REQUEST, message);
        }

        activite.setClient(client);
        activite.setCalories(estimerCalories(activite.getIntensite(),
                client.getPoids(), activite.getDureeMinutes()));
        ActiviteSportive saved = activiteRepository.save(activite);
        return ResponseEntity.status(HttpStatus.CREATED).body(activiteToMap(saved));
    }

    /**
     * PUT /api/clients/activites/{id}
     * Mêmes champs que la création ; les calories sont recalculées.
     */
    @PutMapping("/activites/{id}")
    @Transactional
    public ResponseEntity<?> modifierActivite(@PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        ActiviteSportive activite = activiteRepository.findById(id).orElse(null);
        if (activite == null || !activite.getClient().getId().equals(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Activité introuvable.");
        }

        String message = remplirActivite(activite, body, activite.getClient());
        if (message != null) {
            return erreur(HttpStatus.BAD_REQUEST, message);
        }
        activite.setCalories(estimerCalories(activite.getIntensite(),
                activite.getClient().getPoids(), activite.getDureeMinutes()));
        return ResponseEntity.ok(activiteToMap(activiteRepository.save(activite)));
    }

    /** DELETE /api/clients/activites/{id} */
    @DeleteMapping("/activites/{id}")
    @Transactional
    public ResponseEntity<?> supprimerActivite(@PathVariable Integer id,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        ActiviteSportive activite = activiteRepository.findById(id).orElse(null);
        if (activite == null || !activite.getClient().getId().equals(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Activité introuvable.");
        }
        activiteRepository.delete(activite);
        return ResponseEntity.ok(Map.of("message", "Activité supprimée avec succès."));
    }

    // ================================================================
    // US22 — HISTORIQUE SPORTIF
    // ================================================================

    /**
     * GET /api/clients/activites?debut=2026-12-01&fin=2026-12-14
     * Journal des activités, du plus récent au plus ancien, filtrable par période.
     */
    @GetMapping("/activites")
    public ResponseEntity<?> mesActivites(
            @RequestParam(required = false) String debut,
            @RequestParam(required = false) String fin,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        List<ActiviteSportive> activites;
        if (debut != null || fin != null) {
            LocalDateTime[] bornes = periode(debut, fin);
            if (bornes == null) {
                return erreur(HttpStatus.BAD_REQUEST,
                        "Dates invalides : utilisez le format AAAA-MM-JJ.");
            }
            activites = activiteRepository
                    .findByClientIdAndDateActiviteBetweenOrderByDateActiviteDesc(
                            clientId, bornes[0], bornes[1]);
        } else {
            activites = activiteRepository.findByClientIdOrderByDateActiviteDesc(clientId);
        }

        long totalMinutes = activites.stream()
                .mapToLong(a -> a.getDureeMinutes() == null ? 0 : a.getDureeMinutes()).sum();
        BigDecimal totalCalories = activites.stream()
                .map(a -> a.getCalories() == null ? BigDecimal.ZERO : a.getCalories())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nombre", activites.size());
        body.put("totalMinutes", totalMinutes);
        body.put("totalCalories", totalCalories);
        body.put("activites", activites.stream().map(this::activiteToMap).toList());
        return ResponseEntity.ok(body);
    }

    // ================================================================
    // SAISIE D'UNE MESURE DE POIDS (alimente la courbe US37)
    // ================================================================

    /**
     * POST /api/clients/poids
     * Body : { "poids": 72.5, "date"?: "2026-12-14", "note"?: "matin" }
     */
    @PostMapping("/poids")
    @Transactional
    public ResponseEntity<?> enregistrerPoids(@RequestBody Map<String, Object> body,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        BigDecimal poids = lireDecimal(body.get("poids"));
        if (poids == null
                || poids.compareTo(new BigDecimal("20")) < 0
                || poids.compareTo(new BigDecimal("350")) > 0) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le poids doit être compris entre 20 et 350 kg.");
        }

        LocalDateTime date = LocalDateTime.now();
        Object dateBrute = body.get("date");
        if (dateBrute != null && !String.valueOf(dateBrute).isBlank()) {
            LocalDateTime parsed = lireDate(String.valueOf(dateBrute));
            if (parsed == null) {
                return erreur(HttpStatus.BAD_REQUEST,
                        "Date invalide : utilisez le format AAAA-MM-JJ.");
            }
            if (parsed.isAfter(LocalDateTime.now())) {
                return erreur(HttpStatus.BAD_REQUEST,
                        "La date de mesure ne peut pas être dans le futur.");
            }
            date = parsed;
        }

        HistoriquePoids mesure = new HistoriquePoids(client, poids, date);
        Object note = body.get("note");
        if (note != null && !String.valueOf(note).isBlank()) {
            mesure.setNote(String.valueOf(note).trim());
        }
        poidsRepository.save(mesure);

        // La dernière mesure du jour met à jour le poids courant du profil.
        client.setPoids(poids);
        clientRepository.save(client);

        Map<String, Object> reponse = new HashMap<>();
        reponse.put("message", "Poids enregistré avec succès.");
        reponse.put("poids", poids);
        reponse.put("date", mesure.getDateMesure());
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    // ================================================================
    // US37 — DONNÉES POUR GRAPHIQUES
    // ================================================================

    /**
     * GET /api/clients/statistiques/poids?jours=30
     * Courbe : [{ date, poids }] en ordre chronologique.
     */
    @GetMapping("/statistiques/poids")
    public ResponseEntity<?> courbePoids(@RequestParam(required = false) Integer jours,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        LocalDateTime[] bornes = periodeJours(jours);
        List<Map<String, Object>> points = poidsRepository
                .findByClientIdAndDateMesureBetweenOrderByDateMesureAsc(
                        clientId, bornes[0], bornes[1])
                .stream()
                .map(h -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("date", h.getDateMesure());
                    m.put("poids", h.getPoids());
                    return m;
                })
                .toList();
        return ResponseEntity.ok(points);
    }

    /**
     * GET /api/clients/statistiques/calories?jours=30
     * Barres : [{ date, calories }] — calories sportives dépensées par jour.
     * (Les calories consommées exigeront le journal alimentaire, US8.)
     */
    @GetMapping("/statistiques/calories")
    public ResponseEntity<?> barresCalories(@RequestParam(required = false) Integer jours,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        LocalDateTime[] bornes = periodeJours(jours);
        return ResponseEntity.ok(caloriesParJour(clientId, bornes[0], bornes[1]));
    }

    /**
     * GET /api/clients/statistiques?jours=30
     * Ensemble complet pour le tableau de bord / graphiques : courbe de poids,
     * barres de calories dépensées, objectif courant, poids actuel, totaux
     * sportifs.
     */
    @GetMapping("/statistiques")
    @Transactional(readOnly = true)
    public ResponseEntity<?> mesStatistiques(@RequestParam(required = false) Integer jours,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        Client client = clientRepository.findById(clientId).orElse(null);
        if (client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }
        LocalDateTime[] bornes = periodeJours(jours);

        List<ActiviteSportive> activites = activiteRepository
                .findByClientIdAndDateActiviteBetweenOrderByDateActiviteAsc(
                        clientId, bornes[0], bornes[1]);
        long minutes = activites.stream()
                .mapToLong(a -> a.getDureeMinutes() == null ? 0 : a.getDureeMinutes()).sum();
        BigDecimal calories = activites.stream()
                .map(a -> a.getCalories() == null ? BigDecimal.ZERO : a.getCalories())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("periodeJours", java.time.Duration.between(bornes[0], bornes[1]).toDays());
        result.put("objectif", client.getObjectif() == null ? null : client.getObjectif().name());
        result.put("poidsActuel", client.getPoids());
        result.put("poids", poidsRepository
                .findByClientIdAndDateMesureBetweenOrderByDateMesureAsc(
                        clientId, bornes[0], bornes[1])
                .stream().map(h -> Map.<String, Object>of(
                        "date", h.getDateMesure(), "poids", h.getPoids()))
                .toList());
        result.put("caloriesDepenseesParJour", caloriesParJour(clientId, bornes[0], bornes[1]));
        result.put("nombreActivites", activites.size());
        result.put("minutesSportives", minutes);
        result.put("caloriesDepenseesTotal", calories);
        result.put("nombreChangementsObjectif", objectifRepository.countByClientId(clientId));
        return ResponseEntity.ok(result);
    }

    // ================================================================
    // US38 — HISTORIQUE DES PROGRÈS ET COMPARAISON DE PÉRIODES
    // ================================================================

    /**
     * GET /api/clients/historique?debut=2026-11-01&fin=2026-12-14
     * Rassemble mesures de poids, changements d'objectif et activités
     * sur la période demandée (toute l'historique par défaut).
     */
    @GetMapping("/historique")
    public ResponseEntity<?> historiqueProgres(
            @RequestParam(required = false) String debut,
            @RequestParam(required = false) String fin,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        LocalDateTime[] bornes = (debut != null || fin != null)
                ? periode(debut, fin)
                : new LocalDateTime[] { LocalDate.of(1900, 1, 1).atStartOfDay(),
                        LocalDate.now().atTime(23, 59, 59) };
        if (bornes == null) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Dates invalides : utilisez le format AAAA-MM-JJ.");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("debut", bornes[0].toLocalDate());
        body.put("fin", bornes[1].toLocalDate());
        body.put("poids", poidsRepository
                .findByClientIdAndDateMesureBetweenOrderByDateMesureAsc(
                        clientId, bornes[0], bornes[1])
                .stream().map(h -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("date", h.getDateMesure());
                    m.put("poids", h.getPoids());
                    m.put("note", h.getNote());
                    return m;
                }).toList());
        body.put("objectifs", objectifRepository
                .findByClientIdAndDateChangementBetweenOrderByDateChangementAsc(
                        clientId, bornes[0], bornes[1])
                .stream().map(o -> Map.<String, Object>of(
                        "objectif", o.getObjectif().name(),
                        "dateChangement", o.getDateChangement()))
                .toList());
        body.put("activites", activiteRepository
                .findByClientIdAndDateActiviteBetweenOrderByDateActiviteDesc(
                        clientId, bornes[0], bornes[1])
                .stream().map(this::activiteToMap).toList());
        return ResponseEntity.ok(body);
    }

    /**
     * GET /api/clients/progres/comparaison
     * ?p1debut&p1fin&p2debut&p2fin (AAAA-MM-JJ obligatoires)
     * Compare deux périodes : poids début/fin/variation, activités, minutes,
     * calories dépensées, changements d'objectif.
     */
    @GetMapping("/progres/comparaison")
    public ResponseEntity<?> comparerPeriodes(
            @RequestParam String p1debut, @RequestParam String p1fin,
            @RequestParam String p2debut, @RequestParam String p2fin,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        LocalDateTime[] p1 = periode(p1debut, p1fin);
        LocalDateTime[] p2 = periode(p2debut, p2fin);
        if (p1 == null || p2 == null) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Dates invalides : utilisez le format AAAA-MM-JJ.");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("periode1", resumerPeriode(clientId, p1[0], p1[1]));
        body.put("periode2", resumerPeriode(clientId, p2[0], p2[1]));
        return ResponseEntity.ok(body);
    }

    // ================================================================
    // HELPERS
    // ================================================================

    /**
     * Applique les champs du body sur l'activité ; retourne un message d'erreur ou
     * null.
     */
    private String remplirActivite(ActiviteSportive activite, Map<String, Object> body,
            Client client) {
        Integer duree = lireEntier(body.get("dureeMinutes"));
        if (duree == null || duree <= 0) {
            return "La durée doit être saisie en minutes et supérieure à 0.";
        }
        Object intensiteBrute = body.get("intensite");
        ActiviteSportive.Intensite intensite;
        try {
            intensite = ActiviteSportive.Intensite.valueOf(
                    String.valueOf(intensiteBrute).trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return "L'intensité doit être FAIBLE, MODEREE ou ELEVEE.";
        }

        Exercice exercice = null;
        Object exerciceIdBrut = body.get("exerciceId");
        boolean exercicePresent = exerciceIdBrut != null;
        if (exercicePresent) {
            Integer exerciceId = lireEntier(exerciceIdBrut);
            exercice = exerciceId == null ? null : exerciceRepository.findById(exerciceId).orElse(null);
            if (exercice == null) {
                return "Exercice introuvable.";
            }
        }

        String nom = body.get("nom") == null ? null : String.valueOf(body.get("nom")).trim();
        boolean miseAJour = activite.getId() != null;
        if ((nom == null || nom.isBlank()) && exercice == null) {
            if (miseAJour && activite.getNom() != null && !exercicePresent) {
                nom = activite.getNom(); // modification : on garde le libellé courant
                exercice = activite.getExercice();
            } else {
                return "Indiquez le nom de l'activité ou un exercice de la bibliothèque.";
            }
        }
        if ((nom == null || nom.isBlank()) && exercice != null) {
            nom = exercice.getNom();
        }

        LocalDateTime date;
        Object dateBrute = body.get("date");
        if (dateBrute != null && !String.valueOf(dateBrute).isBlank()) {
            LocalDateTime parsed = lireDate(String.valueOf(dateBrute));
            if (parsed == null) {
                return "Date invalide : utilisez le format AAAA-MM-JJ.";
            }
            if (parsed.isAfter(LocalDateTime.now().plusMinutes(1))) {
                return "La date de l'activité ne peut pas être dans le futur.";
            }
            date = parsed;
        } else {
            date = miseAJour && activite.getDateActivite() != null
                    ? activite.getDateActivite() // modification : date conservée si absente
                    : LocalDateTime.now();
        }

        activite.setNom(nom);
        activite.setExercice(exercice);
        activite.setDureeMinutes(duree);
        activite.setIntensite(intensite);
        activite.setDateActivite(date);
        return null;
    }

    private Map<String, Object> activiteToMap(ActiviteSportive a) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", a.getId());
        m.put("nom", a.getNom());
        m.put("exerciceId", a.getExercice() == null ? null : a.getExercice().getId());
        m.put("photo", a.getExercice() == null ? null : a.getExercice().getPhoto());
        m.put("date", a.getDateActivite());
        m.put("dureeMinutes", a.getDureeMinutes());
        m.put("intensite", a.getIntensite().name());
        m.put("calories", a.getCalories());
        return m;
    }

    /** Résumé d'une période pour la comparaison US38. */
    private Map<String, Object> resumerPeriode(Integer clientId,
            LocalDateTime debut, LocalDateTime fin) {
        List<HistoriquePoids> poids = poidsRepository
                .findByClientIdAndDateMesureBetweenOrderByDateMesureAsc(clientId, debut, fin);
        List<ActiviteSportive> activites = activiteRepository
                .findByClientIdAndDateActiviteBetweenOrderByDateActiviteAsc(clientId, debut, fin);
        List<HistoriqueObjectif> objectifs = objectifRepository
                .findByClientIdAndDateChangementBetweenOrderByDateChangementAsc(
                        clientId, debut, fin);

        BigDecimal poidsDebut = poids.isEmpty() ? null : poids.get(0).getPoids();
        BigDecimal poidsFin = poids.isEmpty() ? null : poids.get(poids.size() - 1).getPoids();
        BigDecimal variation = (poidsDebut == null || poidsFin == null)
                ? null
                : poidsFin.subtract(poidsDebut);

        Map<String, Object> resume = new LinkedHashMap<>();
        resume.put("debut", debut.toLocalDate());
        resume.put("fin", fin.toLocalDate());
        resume.put("nombreMesuresPoids", poids.size());
        resume.put("poidsDebut", poidsDebut);
        resume.put("poidsFin", poidsFin);
        resume.put("variationPoids", variation);
        resume.put("nombreActivites", activites.size());
        resume.put("minutesSportives", activites.stream()
                .mapToLong(a -> a.getDureeMinutes() == null ? 0 : a.getDureeMinutes()).sum());
        resume.put("caloriesDepensees", activites.stream()
                .map(a -> a.getCalories() == null ? BigDecimal.ZERO : a.getCalories())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        resume.put("nombreChangementsObjectif", objectifs.size());
        resume.put("dernierObjectif", objectifs.isEmpty() ? null
                : objectifs.get(objectifs.size() - 1).getObjectif().name());
        return resume;
    }

    /** Somme des calories d'activités groupées par jour, ordre chronologique. */
    private List<Map<String, Object>> caloriesParJour(Integer clientId,
            LocalDateTime debut, LocalDateTime fin) {
        Map<LocalDate, BigDecimal> parJour = new LinkedHashMap<>();
        for (ActiviteSportive a : activiteRepository
                .findByClientIdAndDateActiviteBetweenOrderByDateActiviteAsc(clientId, debut, fin)) {
            LocalDate jour = a.getDateActivite().toLocalDate();
            BigDecimal kcal = a.getCalories() == null ? BigDecimal.ZERO : a.getCalories();
            parJour.merge(jour, kcal, BigDecimal::add);
        }
        List<Map<String, Object>> liste = new ArrayList<>();
        for (Map.Entry<LocalDate, BigDecimal> e : parJour.entrySet()) {
            Map<String, Object> m = new HashMap<>();
            m.put("date", e.getKey());
            m.put("calories", e.getValue());
            liste.add(m);
        }
        return liste;
    }

    /**
     * Convertit deux dates AAAA-MM-JJ en bornes LocalDateTime [début 00:00, fin
     * 23:59:59].
     */
    private LocalDateTime[] periode(String debut, String fin) {
        try {
            LocalDate d = debut == null || debut.isBlank()
                    ? LocalDate.of(1900, 1, 1)
                    : LocalDate.parse(debut.trim());
            LocalDate f = fin == null || fin.isBlank()
                    ? LocalDate.now()
                    : LocalDate.parse(fin.trim());
            if (f.isBefore(d)) {
                return null;
            }
            return new LocalDateTime[] { d.atStartOfDay(), f.atTime(23, 59, 59) };
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Bornes des N derniers jours (défaut 30, min 1, max 365). */
    private LocalDateTime[] periodeJours(Integer jours) {
        int j = jours == null ? 30 : Math.min(Math.max(jours, 1), 365);
        return new LocalDateTime[] {
                LocalDate.now().minusDays(j - 1L).atStartOfDay(),
                LocalDate.now().atTime(23, 59, 59) };
    }

    private static LocalDateTime lireDate(String valeur) {
        try {
            return LocalDate.parse(valeur.trim()).atStartOfDay();
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(valeur.trim());
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }

    private static Integer lireEntier(Object o) {
        if (o == null)
            return null;
        try {
            return Integer.valueOf(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal lireDecimal(Object o) {
        if (o == null)
            return null;
        try {
            return new BigDecimal(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
