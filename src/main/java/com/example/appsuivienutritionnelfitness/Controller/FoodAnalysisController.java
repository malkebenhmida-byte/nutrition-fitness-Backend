package com.example.appsuivienutritionnelfitness.Controller;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * Analyse d'image alimentaire via le workflow n8n + IA.
 *
 * Flux :
 *   App Android → POST /api/client/analyze-food (multipart image)
 *       → Spring Boot valide session + fichier
 *       → Transmet l'image au webhook n8n (Docker port 8088)
 *       → n8n analyse avec l'IA (OpenAI Vision / Gemini)
 *       → Spring Boot relaie la réponse JSON au mobile
 *
 * Endpoints :
 *   POST /api/client/analyze-food         → analyse une image
 *   GET  /api/client/analyze-food/status  → vérifie que n8n est joignable
 */
@RestController
@RequestMapping("/api/client")
public class FoodAnalysisController {

    private static final Logger log = LoggerFactory.getLogger(FoodAnalysisController.class);

    private static final String IMAGE_FIELD = "image";

    private static final Set<String> TYPES_AUTORISES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );

    private static final long TAILLE_MAX_OCTETS = 10L * 1024 * 1024; // 10 Mo

    private final RestTemplate webhookRestTemplate;
    private final RestTemplate statusRestTemplate;
    private final String analyzeFoodUrl;

    public FoodAnalysisController(
            @Value("${app.n8n.analyze-food-url:http://localhost:8088/webhook/analyze-food}")
            String analyzeFoodUrl,
            @Value("${app.n8n.timeout-seconds:120}")
            int timeoutSeconds) {

        this.analyzeFoodUrl = analyzeFoodUrl;

        // RestTemplate pour l'analyse (timeout long — l'IA peut prendre du temps)
        SimpleClientHttpRequestFactory analysisFactory = new SimpleClientHttpRequestFactory();
        analysisFactory.setConnectTimeout(Duration.ofSeconds(5));
        analysisFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.webhookRestTemplate = new RestTemplate(analysisFactory);

        // RestTemplate pour le health-check (timeout court)
        SimpleClientHttpRequestFactory statusFactory = new SimpleClientHttpRequestFactory();
        statusFactory.setConnectTimeout(Duration.ofSeconds(5));
        statusFactory.setReadTimeout(Duration.ofSeconds(5));
        this.statusRestTemplate = new RestTemplate(statusFactory);
    }

    // ================================================================
    //  POST /api/client/analyze-food
    //  Reçoit une image, la transmet à n8n, retourne le JSON d'analyse
    // ================================================================

    @PostMapping(value = "/analyze-food", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> analyserRepas(
            @RequestParam("image") MultipartFile image,
            HttpSession session) {

        // ── 1. Vérification session ───────────────────────────────────
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return json(HttpStatus.UNAUTHORIZED,
                    "{\"message\":\"Veuillez vous connecter.\"}");
        }

        // ── 2. Validation de l'image ──────────────────────────────────
        if (image == null || image.isEmpty()) {
            return json(HttpStatus.BAD_REQUEST,
                    "{\"message\":\"Aucune image reçue. Veuillez sélectionner une photo.\"}");
        }
        if (image.getSize() > TAILLE_MAX_OCTETS) {
            return json(HttpStatus.PAYLOAD_TOO_LARGE,
                    "{\"message\":\"Image trop volumineuse (10 Mo maximum).\"}");
        }
        String contentType = image.getContentType();
        if (contentType == null || !TYPES_AUTORISES.contains(contentType.toLowerCase())) {
            return json(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "{\"message\":\"Format non supporté. Utilisez JPEG, PNG ou WEBP.\"}");
        }

        byte[] bytes;
        try {
            bytes = image.getBytes();
        } catch (IOException e) {
            log.error("[FoodAnalysis] Lecture image impossible : {}", e.getMessage());
            return json(HttpStatus.BAD_REQUEST,
                    "{\"message\":\"Impossible de lire l'image envoyée.\"}");
        }

        String nomFichier = image.getOriginalFilename() != null
                ? image.getOriginalFilename() : "repas.jpg";

        log.info("[FoodAnalysis] clientId={} | fichier={} | taille={}Ko | type={}",
                clientId, nomFichier, image.getSize() / 1024, contentType);

        // ── 3. Transmission au webhook n8n ────────────────────────────
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add(IMAGE_FIELD, new ByteArrayResource(bytes) {
            @Override
            public String getFilename() { return nomFichier; }
        });

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.set("X-Client-Id", clientId.toString());

        try {
            ResponseEntity<String> reponse = webhookRestTemplate.postForEntity(
                    analyzeFoodUrl,
                    new org.springframework.http.HttpEntity<>(body, headers),
                    String.class);

            String contenu = reponse.getBody();
            if (contenu == null || contenu.isBlank()) {
                return json(HttpStatus.BAD_GATEWAY,
                        "{\"message\":\"Le service d'analyse n'a renvoyé aucun résultat.\"}");
            }

            MediaType type = reponse.getHeaders().getContentType() != null
                    ? reponse.getHeaders().getContentType()
                    : MediaType.APPLICATION_JSON;

            log.info("[FoodAnalysis] n8n répondu avec status={}", reponse.getStatusCode());
            return ResponseEntity.status(reponse.getStatusCode())
                    .contentType(type)
                    .body(contenu);

        } catch (org.springframework.web.client.ResourceAccessException e) {
            // Timeout ou connexion refusée
            if (e.getCause() instanceof java.net.SocketTimeoutException) {
                log.error("[FoodAnalysis] Timeout n8n : {}", e.getMessage());
                return json(HttpStatus.GATEWAY_TIMEOUT,
                        "{\"message\":\"L'analyse a pris trop de temps. Réessayez avec une image plus petite.\"}");
            }
            log.error("[FoodAnalysis] n8n inaccessible ({}) : {}", analyzeFoodUrl, e.getMessage());
            return json(HttpStatus.BAD_GATEWAY,
                    "{\"message\":\"Le service d'analyse est momentanément indisponible. Vérifiez que n8n est démarré.\"}");
        } catch (RestClientException e) {
            log.error("[FoodAnalysis] Erreur RestClient : {}", e.getMessage());
            return json(HttpStatus.BAD_GATEWAY,
                    "{\"message\":\"Erreur lors de la communication avec le service d'analyse.\"}");
        } catch (Exception e) {
            log.error("[FoodAnalysis] Erreur inattendue : {}", e.getMessage(), e);
            return json(HttpStatus.INTERNAL_SERVER_ERROR,
                    "{\"message\":\"Erreur interne lors de l'analyse.\"}");
        }
    }

    // ================================================================
    //  GET /api/client/analyze-food/status
    //  Health-check : vérifie que n8n Docker est joignable
    // ================================================================

    @GetMapping("/analyze-food/status")
    public ResponseEntity<String> status(HttpSession session) {

        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return json(HttpStatus.UNAUTHORIZED,
                    "{\"message\":\"Veuillez vous connecter.\"}");
        }

        try {
            // Un GET sur le webhook retourne 404 si n8n tourne mais le workflow
            // n'est pas déclenché par GET — c'est suffisant pour confirmer la connectivité
            statusRestTemplate.getForEntity(analyzeFoodUrl, String.class);
            return json(HttpStatus.OK,
                    "{\"disponible\":true,\"message\":\"Service d'analyse disponible.\"}");
        } catch (org.springframework.web.client.ResourceAccessException e) {
            log.warn("[FoodAnalysis] status check : n8n inaccessible — {}", e.getMessage());
            return json(HttpStatus.OK,
                    "{\"disponible\":false,\"message\":\"Service d'analyse inaccessible. Vérifiez que n8n est démarré.\"}");
        } catch (RestClientException e) {
            // 4xx depuis n8n = n8n tourne mais rejette le GET — considéré comme disponible
            return json(HttpStatus.OK,
                    "{\"disponible\":true,\"message\":\"Service d'analyse disponible.\"}");
        } catch (Exception e) {
            return json(HttpStatus.OK,
                    "{\"disponible\":false,\"message\":\"Impossible de vérifier le service d'analyse.\"}");
        }
    }

    // ── Helper ───────────────────────────────────────────────────────

    private ResponseEntity<String> json(HttpStatus status, String corps) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(corps);
    }
}
