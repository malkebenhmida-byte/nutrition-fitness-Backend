package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.*;
import com.example.appsuivienutritionnelfitness.Repository.*;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Endpoints pour la planification nutritionnelle (espace nutritionniste).
 * Préfixe : /api/pro — nécessite une session pro active.
 */
@RestController
@RequestMapping("/api/pro")
public class NutritionController {

    private static final Logger log = LoggerFactory.getLogger(NutritionController.class);

    private final PlatRepository platRepository;
    private final PlanNutritionnelRepository planRepository;
    private final ObjectifEntityRepository objectifEntityRepository;
    private final ClientRepository clientRepository;
    private final ProfessionnelRepository proRepository;

    public NutritionController(PlatRepository platRepository,
                               PlanNutritionnelRepository planRepository,
                               ObjectifEntityRepository objectifEntityRepository,
                               ClientRepository clientRepository,
                               ProfessionnelRepository proRepository) {
        this.platRepository = platRepository;
        this.planRepository = planRepository;
        this.objectifEntityRepository = objectifEntityRepository;
        this.clientRepository = clientRepository;
        this.proRepository = proRepository;
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("message", msg));
    }

    // ================================================================
    //  LISTE DES PLATS
    // ================================================================

    /**
     * GET /api/pro/plats
     * Params optionnels :
     *   ?typeRepas=DEJEUNER  — filtrer par type de repas
     *   ?search=salade        — recherche par nom
     * Retourne les plats actifs avec leurs macros par portion.
     */
    @GetMapping("/plats")
    public ResponseEntity<?> listerPlats(
            @RequestParam(required = false) String typeRepas,
            @RequestParam(required = false) String search,
            HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        List<Plat> plats;
        if (search != null && !search.isBlank()) {
            if (typeRepas != null && !typeRepas.isBlank()) {
                plats = platRepository.searchByNomAndType(
                        TypeRepas.valueOf(typeRepas), search.trim());
            } else {
                plats = platRepository.searchByNom(search.trim());
            }
        } else if (typeRepas != null && !typeRepas.isBlank()) {
            plats = platRepository.findByActifTrueAndTypeRepas(
                    TypeRepas.valueOf(typeRepas));
        } else {
            plats = platRepository.findByActifTrue();
        }

        List<Map<String, Object>> result = plats.stream()
                .map(this::platToMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    /**
     * GET /api/pro/plats/{id}
     * Retourne un plat avec la liste de ses ingrédients.
     */
    @GetMapping("/plats/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> detailPlat(@PathVariable Integer id,
                                        HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        Plat plat = platRepository.findById(id).orElse(null);
        if (plat == null) {
            return erreur(HttpStatus.NOT_FOUND, "Plat introuvable.");
        }

        Map<String, Object> result = platToMap(plat);

        // Inclure les ingrédients (nécessite une transaction)
        List<Map<String, Object>> ingredients = plat.getIngredients().stream()
                .map(pa -> {
                    Map<String, Object> ing = new HashMap<>();
                    Aliment a = pa.getAliment();
                    ing.put("alimentId", a.getId());
                    ing.put("nom", a.getNomFr());
                    ing.put("quantiteG", pa.getQuantiteG());
                    ing.put("kcal", a.getKcal100g()
                            .multiply(pa.getQuantiteG())
                            .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
                    ing.put("proteines", a.getProteines100g()
                            .multiply(pa.getQuantiteG())
                            .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
                    ing.put("glucides", a.getGlucides100g()
                            .multiply(pa.getQuantiteG())
                            .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
                    ing.put("lipides", a.getLipides100g()
                            .multiply(pa.getQuantiteG())
                            .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
                    return ing;
                })
                .collect(Collectors.toList());
        result.put("ingredients", ingredients);

        return ResponseEntity.ok(result);
    }

    // ================================================================
    //  PLAN NUTRITIONNEL — LECTURE
    // ================================================================

    /**
     * GET /api/pro/clients/{clientId}/plan
     * Retourne le plan nutritionnel le plus récent du client
     * avec tous ses repas et les détails des plats assignés.
     */
    @GetMapping("/clients/{clientId}/plan")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getPlan(@PathVariable Integer clientId,
                                     HttpSession session) {

        if (session.getAttribute("proId") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        if (!clientRepository.existsById(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        PlanNutritionnel plan = planRepository
                .findLatestByClientId(clientId)
                .orElse(null);

        log.info("getPlan: clientId={}, planTrouve={}", clientId,
                plan != null ? "planId=" + plan.getId() +
                        " clientId=" + plan.getClient().getId() : "null");

        if (plan == null) {
            return ResponseEntity.ok(Map.of(
                    "message", "Aucun plan nutritionnel pour ce client.",
                    "plan", (Object) null
            ));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", plan.getId());
        result.put("titre", plan.getTitre());
        result.put("dateDebut", plan.getDateDebut());
        result.put("dateFin", plan.getDateFin());
        result.put("kcalCible", plan.getKcalCible());
        result.put("notes", plan.getNotes());
        result.put("dateCreation", plan.getDateCreation());

        List<Map<String, Object>> repas = plan.getRepas().stream()
                .map(r -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", r.getId());
                    m.put("jour", r.getJour());
                    m.put("typeRepas", r.getTypeRepas().name());
                    m.put("nbPortions", r.getNbPortions());
                    Plat p = r.getPlat();
                    m.put("platId", p.getId());
                    m.put("platNom", p.getNomFr());
                    m.put("kcal", p.getKcalPortion());
                    m.put("proteines", p.getProteinesPortion());
                    m.put("glucides", p.getGlucidesPortion());
                    m.put("lipides", p.getLipidesPortion());
                    return m;
                })
                .collect(Collectors.toList());
        result.put("repas", repas);

        return ResponseEntity.ok(result);
    }

    // ================================================================
    //  PLAN NUTRITIONNEL — CRÉATION / MISE À JOUR
    // ================================================================

    /**
     * POST /api/pro/clients/{clientId}/plan
     * Body :
     * {
     *   "titre": "Plan semaine 1",
     *   "dateDebut": "2024-11-10",
     *   "dateFin": "2024-11-16",
     *   "kcalCible": 2000,
     *   "repas": [
     *     { "platId": 5, "jour": 1, "typeRepas": "PETIT_DEJEUNER", "nbPortions": 1.0 },
     *     ...
     *   ]
     * }
     *
     * Remplace le plan existant s'il y en a un.
     */
    @PostMapping("/clients/{clientId}/plan")
    @Transactional
    public ResponseEntity<?> sauvegarderPlan(
            @PathVariable Integer clientId,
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

        // Récupérer la liste des repas depuis le body
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> repasList = (List<Map<String, Object>>) body.get("repas");

        if (repasList == null || repasList.isEmpty()) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Veuillez sélectionner au moins un repas.");
        }

        // Supprimer le plan existant (remplacement)
        planRepository.findAllByClientId(clientId)
                .forEach(planRepository::delete);

        // Récupérer ou créer l'Objectif entity qui correspond au client
        Objectif objectifEntity = getOrCreateObjectif(client);

        // Créer le nouveau plan
        PlanNutritionnel plan = new PlanNutritionnel();
        plan.setNutritionniste(pro);
        plan.setClient(client);
        plan.setObjectif(objectifEntity);
        plan.setTitre((String) body.getOrDefault("titre", "Plan nutritionnel"));
        plan.setDateDebut(parseDate(body.get("dateDebut")));
        plan.setDateFin(parseDate(body.get("dateFin")));
        plan.setKcalCible(body.get("kcalCible") != null
                ? ((Number) body.get("kcalCible")).intValue() : null);
        plan.setNotes((String) body.get("notes"));

        // Créer les repas
        for (Map<String, Object> r : repasList) {
            Integer platId = ((Number) r.get("platId")).intValue();
            Plat plat = platRepository.findById(platId).orElse(null);
            if (plat == null) continue;

            PlanRepas repas = new PlanRepas();
            repas.setPlan(plan);
            repas.setPlat(plat);
            repas.setJour(((Number) r.get("jour")).intValue());
            repas.setTypeRepas(TypeRepas.valueOf((String) r.get("typeRepas")));
            repas.setNbPortions(r.get("nbPortions") != null
                    ? new BigDecimal(r.get("nbPortions").toString())
                    : BigDecimal.ONE);

            plan.getRepas().add(repas);
        }

        planRepository.save(plan);

        return ResponseEntity.ok(Map.of(
                "message", "Plan nutritionnel enregistré avec succès.",
                "id", plan.getId(),
                "nbRepas", plan.getRepas().size()
        ));
    }

    // ================================================================
    //  HELPERS
    // ================================================================

    /** Map d'un Plat vers une réponse JSON avec macros (sans lazy loading). */
    private Map<String, Object> platToMap(Plat p) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", p.getId());
        m.put("nomFr", p.getNomFr());
        m.put("nomAr", p.getNomAr());
        m.put("description", p.getDescription());
        m.put("instructions", p.getInstructions());
        m.put("typeRepas", p.getTypeRepas() != null
                ? p.getTypeRepas().name() : null);
        m.put("visibilite", p.getVisibilite() != null
                ? p.getVisibilite().name() : null);
        m.put("kcal", p.getKcalPortion());
        m.put("proteines", p.getProteinesPortion());
        m.put("glucides", p.getGlucidesPortion());
        m.put("lipides", p.getLipidesPortion());
        m.put("fibres", p.getFibresPortion());
        m.put("dateCreation", p.getDateCreation());
        return m;
    }

    /** Trouve ou crée l'entité Objectif correspondant au client. */
    private Objectif getOrCreateObjectif(Client client) {
        if (client.getObjectif() == null) {
            // Si le client n'a pas d'objectif, prendre le premier de la table
            return objectifEntityRepository.findAll().stream()
                    .findFirst()
                    .orElseGet(() -> {
                        Objectif o = new Objectif();
                        o.setCode("maintenir_masse");
                        o.setNomFr("Maintenir sa masse");
                        return objectifEntityRepository.save(o);
                    });
        }

        String code = client.getObjectif().name();
        return objectifEntityRepository.findByCode(code)
                .orElseGet(() -> {
                    Objectif o = new Objectif();
                    o.setCode(code);
                    o.setNomFr(labelObjectif(code));
                    return objectifEntityRepository.save(o);
                });
    }

    private String labelObjectif(String code) {
        return switch (code) {
            case "perdre_poids" -> "Perdre du poids";
            case "gagne_poids" -> "Prendre du poids";
            case "maintenir_masse" -> "Maintenir sa masse";
            case "ameliorer_condition" -> "Améliorer sa condition";
            default -> code;
        };
    }

    private LocalDate parseDate(Object value) {
        if (value == null) return LocalDate.now();
        if (value instanceof LocalDate) return (LocalDate) value;
        return LocalDate.parse(value.toString());
    }
}
