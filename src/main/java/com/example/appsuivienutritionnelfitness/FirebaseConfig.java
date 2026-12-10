package com.example.appsuivienutritionnelfitness;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Initialise Firebase Admin SDK au démarrage de l'application.
 *
 * Place le fichier de clé de service Google dans :
 *   src/main/resources/firebase-service-account.json
 *
 * Pour obtenir ce fichier :
 *   Firebase Console → Paramètres projet → Comptes de service
 *   → "Générer une nouvelle clé privée" → télécharger le JSON
 *   → renommer en firebase-service-account.json et placer dans src/main/resources/
 */
@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${app.firebase.credentials-file:firebase-service-account.json}")
    private String credentialsFile;

    @PostConstruct
    public void initialiser() {
        // Éviter la double initialisation en cas de rechargement du contexte
        if (!FirebaseApp.getApps().isEmpty()) {
            log.info("[Firebase] Déjà initialisé.");
            return;
        }

        try {
            InputStream serviceAccount = chargerFichierCredentials();
            if (serviceAccount == null) {
                log.warn("[Firebase] Fichier de credentials introuvable ({})." +
                         " Les notifications push seront désactivées.", credentialsFile);
                return;
            }

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            FirebaseApp.initializeApp(options);
            log.info("[Firebase] Admin SDK initialisé avec succès.");

        } catch (Exception e) {
            log.error("[Firebase] Erreur d'initialisation : {}. " +
                      "Les notifications push seront désactivées.", e.getMessage());
        }
    }

    /**
     * Cherche le fichier de credentials dans classpath, puis dans le système de fichiers.
     */
    private InputStream chargerFichierCredentials() {
        // 1. Chercher dans classpath (src/main/resources/)
        InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(credentialsFile);
        if (stream != null) {
            log.info("[Firebase] Credentials chargés depuis classpath : {}", credentialsFile);
            return stream;
        }

        // 2. Chercher comme chemin absolu/relatif
        try {
            FileInputStream fis = new FileInputStream(credentialsFile);
            log.info("[Firebase] Credentials chargés depuis : {}", credentialsFile);
            return fis;
        } catch (Exception e) {
            return null;
        }
    }
}
