package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Repository.ProfessionnelRepository;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;

import jakarta.servlet.http.HttpSession;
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

    // Identifiants admin codés en dur (pas de table admin nécessaire)
    private static final String ADMIN_EMAIL    = "admin@nutrifit.com";
    private static final String ADMIN_PASSWORD = "Admin2024!";

    private final ProfessionnelRepository proRepository;
    private final ClientRepository clientRepository;

    public AdminController(ProfessionnelRepository proRepository,
                           ClientRepository clientRepository) {
        this.proRepository = proRepository;
        this.clientRepository = clientRepository;
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("message", msg));
    }

    // ----------------------------------------------------------------
    //  CONNEXION ADMIN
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
    //  LISTE DES PROFESSIONNELS EN ATTENTE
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
    //  LISTE DE TOUS LES PROFESSIONNELS
    // ----------------------------------------------------------------

    @GetMapping("/professionnels")
    public ResponseEntity<?> getAll(HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        List<Map<String, Object>> list = proRepository.findAll().stream()
                .map(this::toMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(list);
    }

    // ----------------------------------------------------------------
    //  ACTIVER UN PROFESSIONNEL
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

        return ResponseEntity.ok(Map.of(
                "message", pro.getPrenom() + " " + pro.getNom() + " a été activé avec succès."
        ));
    }

    // ----------------------------------------------------------------
    //  REJETER / SUPPRIMER UN PROFESSIONNEL
    // ----------------------------------------------------------------

    @DeleteMapping("/professionnels/{id}")
    public ResponseEntity<?> rejeter(@PathVariable Integer id,
                                     HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        Professionnel pro = proRepository.findById(id).orElse(null);
        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }

        proRepository.delete(pro);
        return ResponseEntity.ok(Map.of("message", "Compte rejeté et supprimé."));
    }

    // ----------------------------------------------------------------
    //  TÉLÉCHARGER / VISUALISER LE CV D'UN PROFESSIONNEL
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
    //  REJETER / SUPPRIMER UN PROFESSIONNEL
    // ----------------------------------------------------------------

    @DeleteMapping("/professionnels/{id}")
    public ResponseEntity<?> rejeter(@PathVariable Integer id,
                                     HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        Professionnel pro = proRepository.findById(id).orElse(null);
        if (pro == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }

        proRepository.delete(pro);
        return ResponseEntity.ok(Map.of("message", "Compte rejeté et supprimé."));
    }

    // ----------------------------------------------------------------
    //  LISTE DE TOUS LES CLIENTS
    // ----------------------------------------------------------------

    @GetMapping("/clients")
    public ResponseEntity<?> getAllClients(HttpSession session) {
        if (session.getAttribute("admin") == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Accès réservé à l'administrateur.");
        }

        List<Map<String, Object>> list = clientRepository.findAll().stream()
                .map(c -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", c.getId());
                    map.put("nom", c.getNom());
                    map.put("prenom", c.getPrenom());
                    map.put("email", c.getEmail());
                    map.put("numTel", c.getNumTel());
                    map.put("dateNaissance", c.getDateNaissance());
                    map.put("age", c.getAge());
                    map.put("sexe", c.getSexe() != null ? c.getSexe().name() : null);
                    map.put("poids", c.getPoids());
                    map.put("taille", c.getTaille());
                    map.put("objectif", c.getObjectif() != null ? c.getObjectif().name() : null);
                    map.put("dateCreation", c.getDateCreation());
                    map.put("archive", c.getArchive());
                    map.put("dateSuppression", c.getDateSuppression());
                    return map;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(list);
    }

    // ----------------------------------------------------------------
    //  HELPER
    // ----------------------------------------------------------------

    private Map<String, Object> toMap(Professionnel p) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", p.getId());
        map.put("nom", p.getNom());
        map.put("prenom", p.getPrenom());
        map.put("email", p.getEmail());
        map.put("type", p.getType());
        map.put("numeroProfessionnel", p.getNumeroProfessionnel());
        map.put("actif", p.getActif());
        map.put("dateCreation", p.getDateCreation());
        return map;
    }
}
