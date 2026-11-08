package com.example.appsuivienutritionnelfitness.Service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Service d'envoi d'emails pour la vérification du compte,
 * la réinitialisation du mot de passe et le changement d'email.
 */
@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.url:http://localhost:8081}")
    private String appUrl;

    @Value("${spring.mail.username:noreply@fitnessapp.com}")
    private String fromAddress;

    @Autowired
    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Envoie l'email de vérification après l'inscription.
     */
    public void envoyerEmailVerification(String email, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject("Vérifiez votre adresse email");
        message.setText(
                "Bienvenue sur Suivi Nutritionnel Fitness !\n\n"
                        + "Veuillez confirmer votre adresse email en cliquant "
                        + "sur le lien ci-dessous :\n\n"
                        + appUrl + "/api/auth/verify-email?token=" + token + "\n\n"
                        + "Ce lien expire dans 24 heures.\n\n"
                        + "Si vous n'avez pas créé de compte, ignorez cet email.");
        mailSender.send(message);
    }

    /**
     * Envoie l'email de réinitialisation du mot de passe.
     * Le lien pointe vers le backend qui redirige vers le deep link Android.
     */
    public void envoyerEmailResetPassword(String email, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject("Réinitialisation de votre mot de passe");
        message.setText(
                "Bonjour,\n\n"
                        + "Vous avez demandé la réinitialisation de votre "
                        + "mot de passe.\n\n"
                        + "Appuyez sur le lien ci-dessous depuis votre téléphone "
                        + "pour définir un nouveau mot de passe :\n\n"
                        + appUrl + "/api/auth/open-app?token=" + token + "\n\n"
                        + "Ce lien expire dans 15 minutes.\n\n"
                        + "Si vous n'êtes pas à l'origine de cette demande, "
                        + "ignorez cet email.");
        mailSender.send(message);
    }

    /**
     * Envoie l'email de réinitialisation du mot de passe pour un professionnel.
     * Le lien pointe vers le frontend React.
     */
    public void envoyerEmailResetPasswordPro(String email, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject("Réinitialisation de votre mot de passe NutriFit");
        message.setText(
                "Bonjour,\n\n"
                        + "Vous avez demandé la réinitialisation de votre mot de passe "
                        + "sur l'espace professionnel NutriFit.\n\n"
                        + "Cliquez sur le lien ci-dessous pour définir un nouveau mot de passe :\n\n"
                        + "http://localhost:5173/reset-password?token=" + token + "\n\n"
                        + "Ce lien expire dans 15 minutes.\n\n"
                        + "Si vous n'êtes pas à l'origine de cette demande, ignorez cet email.");
        mailSender.send(message);
    }

    /**
     * Envoie l'email de confirmation du changement d'adresse email.
     */
    public void envoyerEmailChangementEmail(String nouvelEmail,
            String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(nouvelEmail);
        message.setSubject("Confirmez votre nouvelle adresse email");
        message.setText(
                "Bonjour,\n\n"
                        + "Vous avez demandé à changer votre adresse email.\n\n"
                        + "Veuillez confirmer votre nouvelle adresse en cliquant "
                        + "sur le lien ci-dessous :\n\n"
                        + appUrl + "/api/auth/verify-new-email?token=" + token + "\n\n"
                        + "Ce lien expire dans 24 heures.\n\n"
                        + "Si vous n'êtes pas à l'origine de cette demande, "
                        + "ignorez cet email.");
        mailSender.send(message);
    }
}
