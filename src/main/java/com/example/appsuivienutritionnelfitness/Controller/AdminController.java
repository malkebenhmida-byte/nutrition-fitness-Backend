package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Repository.ProfessionnelRepository;
import com.example.appsuivienutritionnelfitness.Service.EmailService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Espace administrateur — validation des comptes professionnels.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    // Identifiants admin codés en dur (pas de table admin nécessaire)
    private static final String ADMIN_EMAIL = "admin@nutrifit.com";
    private static final String ADMIN_PASSWORD = "Admin2024!";

    private final ProfessionnelRepository proRepository;
    private final EmailService emailService;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminController(ProfessionnelRepository proRepository,
            EmailService emailService) {
        this.proRepository = proRepository;
        this.emailService = emailService;
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("message", msg));
    }

    // ----------------------------------------------------------------
    // CONNEXION ADMIN
    // ----------------------------------------------------------------

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> req,
            HttpSession session) {
        String email = req.get("email");
        String password = req.get("password");

        if (!ADMIN_EMAIL.equals(email) || !ADMIN_PASSWORD.equals(password)) {
            return erreur(HttpStatus.UNAUTHORIZED, "Identifiants administrateur incorrects.");
        }

        session.setAttribute("admin", true);
        return ResponseEntity.ok(Map.of("message", "Connexion admin réussie."));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Déconnexion réussie."));
    }

    // ----------------------------------------------------------------
    // LISTE DES PROFESSIONNELS EN ATTENTE
    // ----------------------------------------------------------------

    @GetMapping("/professionnels/pending")
    public ResponseEntity<?> getPending(HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        List<Map<String, Object>> list = proRepository.findAll().stream()
                .filter(p -> !p.getActif())
                .map(this::toMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(list);
    }

    // ----------------------------------------------------------------
    // LISTE DE TOUS LES PROFESSIONNELS
    // ----------------------------------------------------------------

    @GetMapping("/professionnels")
    public ResponseEntity<?> getAll(HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        // N'afficher que les professionnels déjà acceptés (actif = true)
        List<Map<String, Object>> list = proRepository.findAll().stream()
                .filter(Professionnel::getActif)
                .map(this::toMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(list);
    }

    // ----------------------------------------------------------------
    // ACTIVER UN PROFESSIONNEL
    // ----------------------------------------------------------------

    @PostMapping("/professionnels/{id}/activer")
    public ResponseEntity<?> activer(@PathVariable Integer id,
            HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        Professionnel pro = proRepository.findById(id).orElse(null);
        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }

        pro.setActif(true);
        proRepository.save(pro);

        // Notifier le professionnel par email
        try {
            emailService.envoyerEmailActivationPro(
                    pro.getEmail(), pro.getPrenom(), pro.getNom());
        } catch (Exception e) {
            log.error("Échec envoi email activation pro {} : {}", pro.getEmail(), e.getMessage());
        }

        return ResponseEntity.ok(Map.of(
                "message", pro.getPrenom() + " " + pro.getNom() + " a été activé avec succès."));
    }

    // ----------------------------------------------------------------
    // TÉLÉCHARGER / VISUALISER LE CV D'UN PROFESSIONNEL
    // ----------------------------------------------------------------

    @GetMapping("/professionnels/{id}/cv")
    public ResponseEntity<?> getCv(@PathVariable Integer id,
            HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        Professionnel pro = proRepository.findById(id).orElse(null);
        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }

        String nomFichier = pro.getNumeroProfessionnel();
        if (nomFichier == null || nomFichier.isBlank()) {
            return erreur(HttpStatus.NOT_FOUND, "Aucun CV enregistré pour ce professionnel.");
        }

        try {
            // Chemin absolu basé sur le répertoire de travail du serveur
            Path dossierCv = Paths.get(System.getProperty("user.dir"), "uploads", "cv");
            Path cheminFichier = dossierCv.resolve(nomFichier).normalize();

            // Sécurité : vérifier que le fichier est bien dans uploads/cv/
            if (!cheminFichier.startsWith(dossierCv)) {
                return erreur(HttpStatus.BAD_REQUEST, "Chemin de fichier invalide.");
            }

            Resource resource = new UrlResource(cheminFichier.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                return erreur(HttpStatus.NOT_FOUND,
                        "Le fichier CV est introuvable. (chemin: " + cheminFichier + ")");
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"cv_" + pro.getPrenom() + "_" + pro.getNom() + ".pdf\"")
                    .body(resource);

        } catch (Exception e) {
            return erreur(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erreur lors de l'accès au CV : " + e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // REJETER / SUPPRIMER UN PROFESSIONNEL
    // ----------------------------------------------------------------

    @DeleteMapping("/professionnels/{id}")
    @Transactional
    public ResponseEntity<?> rejeter(@PathVariable Integer id,
            HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        Professionnel pro = proRepository.findById(id).orElse(null);
        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }

        // 1. Supprimer les repas des plans nutritionnels de ce pro
        entityManager.createNativeQuery(
                "DELETE pr FROM plan_repas pr " +
                        "INNER JOIN plan_nutritionnel pn ON pr.plan_id = pn.id " +
                        "WHERE pn.nutritionniste_id = :id")
                .setParameter("id", id).executeUpdate();

        // 2. Supprimer les plans nutritionnels de ce pro
        entityManager.createNativeQuery(
                "DELETE FROM plan_nutritionnel WHERE nutritionniste_id = :id")
                .setParameter("id", id).executeUpdate();

        // 3. Supprimer les plats créés par ce pro
        entityManager.createNativeQuery(
                "DELETE pa FROM plat_aliment pa " +
                        "INNER JOIN plat p ON pa.plat_id = p.id " +
                        "WHERE p.createur_id = :id")
                .setParameter("id", id).executeUpdate();

        entityManager.createNativeQuery(
                "DELETE pi FROM plat_image pi " +
                        "INNER JOIN plat p ON pi.plat_id = p.id " +
                        "WHERE p.createur_id = :id")
                .setParameter("id", id).executeUpdate();

        entityManager.createNativeQuery(
                "DELETE FROM plat WHERE createur_id = :id")
                .setParameter("id", id).executeUpdate();

        // 4. Supprimer les séances créées par ce pro (détacher exercices d'abord)
        entityManager.createNativeQuery(
                "DELETE se FROM seance_exercice se " +
                        "INNER JOIN seance s ON se.seance_id = s.id " +
                        "WHERE s.professionnel_id = :id")
                .setParameter("id", id).executeUpdate();

        entityManager.createNativeQuery(
                "DELETE FROM seance WHERE professionnel_id = :id")
                .setParameter("id", id).executeUpdate();

        // 5. Supprimer les liens de suivi
        entityManager.createNativeQuery(
                "DELETE FROM suivi_client WHERE professionnel_id = :id")
                .setParameter("id", id).executeUpdate();

        // 6. Supprimer le professionnel
        proRepository.delete(pro);

        return ResponseEntity.ok(Map.of("message", "Compte supprimé avec toutes ses données."));
    }

    // ----------------------------------------------------------------
    // HELPER
    // ----------------------------------------------------------------

    private Map<String, Object> toMap(Professionnel p) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", p.getId());
        map.put("nom", p.getNom());
        map.put("prenom", p.getPrenom());
        map.put("email", p.getEmail());
        map.put("type", p.getType());
        map.put("sexe", p.getSexe());
        map.put("numeroProfessionnel", p.getNumeroProfessionnel());
        map.put("actif", p.getActif());
        map.put("dateCreation", p.getDateCreation());
        return map;
    }
}
