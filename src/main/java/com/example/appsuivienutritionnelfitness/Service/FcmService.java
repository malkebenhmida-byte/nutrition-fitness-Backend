package com.example.appsuivienutritionnelfitness.Service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service d'envoi de notifications push via Firebase Cloud Messaging (FCM).
 * Utilisé pour notifier le client Android quand il reçoit un nouveau message.
 */
@Service
public class FcmService {

    private static final Logger log = LoggerFactory.getLogger(FcmService.class);

    /**
     * Envoie une notification push à un client Android.
     *
     * @param fcmToken  token FCM de l'appareil Android du client
     * @param titre     titre de la notification
     * @param corps     corps du message affiché dans la notification
     * @param proId     ID du professionnel expéditeur (pour ouvrir la bonne conversation)
     */
    public void envoyerNotification(String fcmToken, String titre, String corps, Integer proId) {
        if (fcmToken == null || fcmToken.isBlank()) {
            log.warn("[FCM] Token FCM absent, notification ignorée.");
            return;
        }

        try {
            Message message = Message.builder()
                    .setToken(fcmToken)
                    .setNotification(Notification.builder()
                            .setTitle(titre)
                            .setBody(corps)
                            .build())
                    // Data payload : permet à l'app Android d'ouvrir la bonne conversation
                    .putData("proId", proId != null ? proId.toString() : "")
                    .putData("type", "nouveau_message")
                    .build();

            String response = FirebaseMessaging.getInstance().send(message);
            log.info("[FCM] Notification envoyée avec succès. messageId={}", response);

        } catch (Exception e) {
            // On ne bloque pas l'envoi du message si la notification échoue
            log.error("[FCM] Échec envoi notification : {}", e.getMessage());
        }
    }
}
