package com.example.appsuivienutritionnelfitness.Controller;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Entity.Message;
import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Entity.StatutSuivi;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import com.example.appsuivienutritionnelfitness.Repository.MessageRepository;
import com.example.appsuivienutritionnelfitness.Repository.ProfessionnelRepository;
import com.example.appsuivienutritionnelfitness.Repository.SuiviClientRepository;
import com.example.appsuivienutritionnelfitness.Service.FcmService;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * API de messagerie entre professionnel et client.
 *
 * Côté professionnel (session proId) :
 * GET /api/pro/messages/{clientId} → historique conversation
 * POST /api/pro/messages/{clientId} → envoyer un message
 * GET /api/pro/messages/{clientId}/nonlus → nombre de messages non lus
 *
 * Côté client (session clientId) :
 * GET /api/client/messages/{proId} → historique conversation
 * POST /api/client/messages/{proId} → envoyer un message
 * GET /api/client/messages/{proId}/nonlus → nombre de messages non lus
 */
@RestController
public class MessageController {

    private static final Logger log = LoggerFactory.getLogger(MessageController.class);

    private final MessageRepository messageRepository;
    private final ClientRepository clientRepository;
    private final ProfessionnelRepository proRepository;
    private final SuiviClientRepository suiviRepository;
    private final FcmService fcmService;

    public MessageController(MessageRepository messageRepository,
            ClientRepository clientRepository,
            ProfessionnelRepository proRepository,
            SuiviClientRepository suiviRepository,
            FcmService fcmService) {
        this.messageRepository = messageRepository;
        this.clientRepository = clientRepository;
        this.proRepository = proRepository;
        this.suiviRepository = suiviRepository;
        this.fcmService = fcmService;
    }

    private ResponseEntity<Map<String, String>> erreur(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("message", msg));
    }

    // ================================================================
    // CÔTÉ PROFESSIONNEL
    // ================================================================

    /**
     * GET /api/pro/messages/{clientId}
     * Retourne toute la conversation avec ce client.
     * Marque automatiquement les messages du client comme lus.
     */
    @GetMapping("/api/pro/messages/{clientId}")
    @Transactional
    public ResponseEntity<?> getConversationPro(@PathVariable Integer clientId,
            HttpSession session) {
        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        if (!clientRepository.existsById(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        try {
            messageRepository.marquerLusParPro(proId, clientId);
            List<Map<String, Object>> messages = messageRepository
                    .findConversation(proId, clientId)
                    .stream()
                    .map(this::messageToMap)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Erreur getConversationPro proId={} clientId={}: {}",
                    proId, clientId, e.getMessage());
            return erreur(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erreur serveur: " + e.getMessage());
        }
    }

    /**
     * POST /api/pro/messages/{clientId}
     * Envoie un message au client.
     * Body : { "contenu": "..." }
     */
    @PostMapping("/api/pro/messages/{clientId}")
    @Transactional
    public ResponseEntity<?> envoyerMessagePro(@PathVariable Integer clientId,
            @RequestBody Map<String, String> body,
            HttpSession session) {
        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        String contenu = body.get("contenu");
        if (contenu == null || contenu.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le message ne peut pas être vide.");
        }
        if (contenu.length() > 2000) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le message ne peut pas dépasser 2000 caractères.");
        }

        Professionnel pro = proRepository.findById(proId).orElse(null);
        Client client = clientRepository.findById(clientId).orElse(null);
        if (pro == null || client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel ou client introuvable.");
        }

        Message msg = new Message();
        msg.setProfessionnel(pro);
        msg.setClient(client);
        msg.setExpediteur(Message.Expediteur.PRO);
        msg.setContenu(contenu.trim());
        msg.setDateEnvoi(LocalDateTime.now());
        msg.setLu(false);

        Message saved = messageRepository.save(msg);

        // Envoyer une notification push au client Android
        String nomPro = pro.getPrenom() + " " + pro.getNom();
        String typePro = "nutritionniste".equals(pro.getType()) ? "Nutritionniste" : "Coach";
        fcmService.envoyerNotification(
                client.getFcmToken(),
                typePro + " " + nomPro,
                contenu.length() > 60 ? contenu.substring(0, 60) + "…" : contenu,
                pro.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(messageToMap(saved));
    }

    /**
     * GET /api/pro/messages/{clientId}/nonlus
     * Retourne le nombre de messages non lus envoyés par ce client.
     */
    @GetMapping("/api/pro/messages/{clientId}/nonlus")
    public ResponseEntity<?> nonLusPro(@PathVariable Integer clientId,
            HttpSession session) {
        Integer proId = (Integer) session.getAttribute("proId");
        if (proId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        long count = messageRepository.countNonLusPro(proId, clientId);
        return ResponseEntity.ok(Map.of("nonLus", count));
    }

    // ================================================================
    // CÔTÉ CLIENT (pour l'app Android)
    // ================================================================

    /**
     * GET /api/client/messages/{proId}
     * Retourne toute la conversation avec ce professionnel.
     */
    @GetMapping("/api/client/messages/{proId}")
    @Transactional
    public ResponseEntity<?> getConversationClient(@PathVariable Integer proId,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        if (!proRepository.existsById(proId)) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }

        messageRepository.marquerLusParClient(proId, clientId);
        List<Map<String, Object>> messages = messageRepository
                .findConversation(proId, clientId)
                .stream()
                .map(this::messageToMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(messages);
    }

    /**
     * POST /api/client/messages/{proId}
     * Le client envoie un message au professionnel.
     * Body : { "contenu": "..." }
     */
    @PostMapping("/api/client/messages/{proId}")
    @Transactional
    public ResponseEntity<?> envoyerMessageClient(@PathVariable Integer proId,
            @RequestBody Map<String, String> body,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }

        String contenu = body.get("contenu");
        if (contenu == null || contenu.isBlank()) {
            return erreur(HttpStatus.BAD_REQUEST, "Le message ne peut pas être vide.");
        }
        if (contenu.length() > 2000) {
            return erreur(HttpStatus.BAD_REQUEST,
                    "Le message ne peut pas dépasser 2000 caractères.");
        }

        Professionnel pro = proRepository.findById(proId).orElse(null);
        Client client = clientRepository.findById(clientId).orElse(null);
        if (pro == null || client == null) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel ou client introuvable.");
        }

        Message msg = new Message();
        msg.setProfessionnel(pro);
        msg.setClient(client);
        msg.setExpediteur(Message.Expediteur.CLIENT);
        msg.setContenu(contenu.trim());
        msg.setDateEnvoi(LocalDateTime.now());
        msg.setLu(false);

        Message saved = messageRepository.save(msg);
        return ResponseEntity.status(HttpStatus.CREATED).body(messageToMap(saved));
    }

    /**
     * GET /api/client/professionnels
     * (alias : GET /api/clients/professionnels)
     * Liste les conversations du client connecté : professionnels dont le suivi
     * est ACTIF, plus ceux avec qui il a déjà échangé des messages. Sert à
     * construire l'écran "Mes conversations" de l'app Android — c'est ici que
     * l'app récupère le proId à passer aux endpoints de messagerie.
     */
    @GetMapping({ "/api/client/professionnels", "/api/clients/professionnels" })
    @Transactional(readOnly = true)
    public ResponseEntity<?> mesProfessionnels(HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        if (!clientRepository.existsById(clientId)) {
            return erreur(HttpStatus.NOT_FOUND, "Client introuvable.");
        }

        Map<Integer, Professionnel> pros = new java.util.LinkedHashMap<>();
        suiviRepository.findProsActifs(clientId, StatutSuivi.ACTIF)
                .forEach(p -> pros.putIfAbsent(p.getId(), p));
        messageRepository.findProsAvecMessages(clientId)
                .forEach(p -> pros.putIfAbsent(p.getId(), p));

        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Professionnel pro : pros.values()) {
            Map<String, Object> c = new HashMap<>();
            c.put("proId", pro.getId());
            c.put("proNom", pro.getPrenom() + " " + pro.getNom());
            c.put("proType", pro.getType());
            c.put("nonLus", messageRepository.countNonLusClient(pro.getId(), clientId));
            messageRepository
                    .findFirstByProfessionnel_IdAndClient_IdOrderByDateEnvoiDesc(
                            pro.getId(), clientId)
                    .ifPresentOrElse(dernier -> {
                        c.put("dernierMessage", dernier.getContenu());
                        c.put("dateDernier", dernier.getDateEnvoi());
                    }, () -> {
                        c.put("dernierMessage", null);
                        c.put("dateDernier", null);
                    });
            result.add(c);
        }

        return ResponseEntity.ok(result);
    }

    /**
     * POST /api/client/messages/{proId}/marquer-lus
     * Marque comme lus les messages envoyés par le professionnel à ce client.
     * À appeler à l'ouverture de la conversation côté mobile.
     */
    @PostMapping("/api/client/messages/{proId}/marquer-lus")
    @Transactional
    public ResponseEntity<?> marquerLusClient(@PathVariable Integer proId,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        if (!proRepository.existsById(proId)) {
            return erreur(HttpStatus.NOT_FOUND, "Professionnel introuvable.");
        }
        messageRepository.marquerLusParClient(proId, clientId);
        return ResponseEntity.ok(Map.of("message", "Messages marqués comme lus."));
    }

    /**
     * GET /api/client/messages/{proId}/nonlus
     * Nombre de messages non lus envoyés par le pro à ce client.
     */
    @GetMapping("/api/client/messages/{proId}/nonlus")
    public ResponseEntity<?> nonLusClient(@PathVariable Integer proId,
            HttpSession session) {
        Integer clientId = (Integer) session.getAttribute("clientId");
        if (clientId == null) {
            return erreur(HttpStatus.UNAUTHORIZED, "Veuillez vous connecter.");
        }
        long count = messageRepository.countNonLusClient(proId, clientId);
        return ResponseEntity.ok(Map.of("nonLus", count));
    }

    // ================================================================
    // HELPER
    // ================================================================

    private Map<String, Object> messageToMap(Message m) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", m.getId());
        map.put("expediteur", m.getExpediteur().name());
        map.put("contenu", m.getContenu());
        map.put("dateEnvoi", m.getDateEnvoi());
        map.put("lu", m.getLu());
        map.put("proId", m.getProfessionnel().getId());
        map.put("clientId", m.getClient().getId());
        return map;
    }
}
