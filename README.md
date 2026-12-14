# Documentation Technique — AppSuivieNutritionnelFitness

## Backend d'une application mobile de suivi nutritionnel et fitness

Application backend développée en **Spring Boot 3.5.7** avec **Java 21** et **MySQL**. Ce backend fournit les APIs REST consommées par une application mobile Android (Kotlin) pour la gestion des comptes utilisateurs, l'authentification (classique et Google), la sécurité du compte (vérification d'email, mot de passe oublié) et la suppression sécurisée du compte.

---

## Sommaire

1. [Stack technologique](#1-stack-technologique)
2. [Structure du projet](#2-structure-du-projet)
3. [Détail des packages et classes](#3-détail-des-packages-et-classes)
4. [Modèle de données — Entité Client](#4-modèle-de-données--entité-client)
5. [API Authentification (AuthController)](#5-api-authentification-authcontroller)
   - [Inscription](#51-inscription)
   - [Connexion classique](#52-connexion-classique)
   - [Connexion Google (détaillée)](#53-connexion-google-détaillée)
   - [Déconnexion](#54-déconnexion)
   - [Vérification de l'email](#55-vérification-de-lemail)
   - [Renvoi de l'email de vérification](#56-renvoi-de-lemail-de-vérification)
   - [Mot de passe oublié (détaillé)](#57-mot-de-passe-oublié-détaillé)
   - [Réinitialisation du mot de passe (détaillé)](#58-réinitialisation-du-mot-de-passe-détaillé)
   - [Changement d'adresse email](#59-changement-dadresse-email)
   - [Confirmation du nouvel email](#510-confirmation-du-nouvel-email)
   - [Suppression sécurisée du compte](#511-suppression-sécurisée-du-compte)
6. [API Client (ClientController)](#6-api-client-clientcontroller)
7. [Service Email (EmailService)](#7-service-email-emailservice)
8. [Service Client (ClientService)](#8-service-client-clientservice)
9. [Configuration (application.properties)](#9-configuration-applicationproperties)
10. [Sécurité et bonnes pratiques](#10-sécurité-et-bonnes-pratiques)
11. [Installation et démarrage](#11-installation-et-démarrage)
12. [Intégration Android Kotlin](#12-intégration-android-kotlin)

---

## 1. Stack technologique

| Composant | Technologie |
|---|---|
| Framework | Spring Boot 3.5.7 |
| Langage | Java 21 |
| Base de données | MySQL |
| ORM | Spring Data JPA / Hibernate |
| Authentification | Session HTTP (HttpSession) + BCrypt |
| Envoi d'emails | Spring Boot Mail (JavaMailSender) |
| Connexion Google | API Google tokeninfo |
| Build | Maven |
| Port | 8081 |

---

## 2. Structure du projet

```
src/main/java/com/example/appsuivienutritionnelfitness/
│
├── AppSuivieNutritionnelFitnessApplication.java   → Classe principale (point d'entrée)
├── TestController.java                            → Contrôleur de test (route /)
│
├── Controller/
│   ├── AuthController.java                         → Authentification, Google, sécurité du compte
│   └── ClientController.java                       → Gestion du profil (modifié par la collègue)
│
├── Entity/
│   └── Client.java                                 → Entité JPA (table client)
│
├── Repository/
│   └── ClientRepository.java                       → Accès aux données (Spring Data JPA)
│
├── Service/
│   ├── ClientService.java                          → Logique métier pour les clients
│   └── EmailService.java                           → Envoi d'emails (vérification, reset, changement)
│
└── dto/
    ├── LoginRequest.java                           → Requête de connexion
    ├── RegisterRequest.java                        → Requête d'inscription
    ├── GoogleLoginRequest.java                     → Requête de connexion Google
    ├── ForgotPasswordRequest.java                  → Requête mot de passe oublié
    ├── ResetPasswordRequest.java                   → Requête réinitialisation mot de passe
    ├── VerifyEmailRequest.java                     → Requête vérification d'email
    ├── ChangeEmailRequest.java                      → Requête changement d'email
    └── DeleteAccountRequest.java                   → Requête suppression de compte
```

---

## 3. Détail des packages et classes

### 3.1 Package racine : `com.example.appsuivienutritionnelfitness`

**AppSuivieNutritionnelFitnessApplication.java**

Classe principale annotée `@SpringBootApplication`. C'est le point d'entrée de l'application. Elle lance le contexte Spring Boot via `SpringApplication.run()`.

**TestController.java**

Contrôleur de test simple avec une route `GET /` qui renvoie un message texte confirmant que l'application fonctionne. Utilisé pour vérifier que le serveur démarre correctement.

---

### 3.2 Package `Controller`

#### AuthController.java

Contrôleur REST principal pour toutes les fonctionnalités d'authentification et de sécurité. Préfixé par `/api/auth`. Il gère 12 endpoints :

| Méthode HTTP | Endpoint | Fonctionnalité |
|---|---|---|
| POST | `/api/auth/register` | Inscription avec email + mot de passe |
| POST | `/api/auth/login` | Connexion classique |
| POST | `/api/auth/google` | Connexion avec Google |
| POST | `/api/auth/logout` | Déconnexion |
| POST | `/api/auth/verify-email` | Vérification de l'email (POST) |
| GET | `/api/auth/verify-email` | Vérification de l'email (GET, pour liens email) |
| POST | `/api/auth/resend-verification` | Renvoyer l'email de vérification |
| POST | `/api/auth/forgot-password` | Demander un reset de mot de passe |
| GET | `/api/auth/reset-password` | Vérifier la validité d'un token de reset (GET) |
| POST | `/api/auth/reset-password` | Réinitialiser le mot de passe (POST) |
| POST | `/api/auth/change-email` | Demander un changement d'email |
| POST | `/api/auth/verify-new-email` | Confirmer le nouvel email (POST) |
| GET | `/api/auth/verify-new-email` | Confirmer le nouvel email (GET) |
| DELETE | `/api/auth/account` | Supprimer son compte (avec confirmation mot de passe) |

Dépendances injectées :
- `ClientRepository` — accès aux données
- `EmailService` — envoi d'emails
- `BCryptPasswordEncoder` — encodage des mots de passe (instancié directement)

Méthodes privées :
- `motDePasseValide(String)` — valide les règles du mot de passe (8-12 caractères, majuscule, minuscule, chiffre, symbole)
- `emailValide(String)` — valide le format de l'email avec regex
- `genererToken()` — génère un UUID aléatoire pour les tokens
- `verifierGoogleToken(String)` — vérifie un jeton ID Google via l'API Google tokeninfo
- `traiterVerificationEmail(String)` — logique commune de vérification d'email
- `traiterVerificationNouvelEmail(String)` — logique commune de confirmation du nouvel email
- `erreur(HttpStatus, String)` — construit une réponse d'erreur standardisée

#### ClientController.java

Contrôleur REST pour la gestion du profil client. Préfixé par `/api/clients`. Géré par la collègue.

| Méthode HTTP | Endpoint | Fonctionnalité |
|---|---|---|
| PUT | `/api/clients/profil` | Modifier le profil (nom, prénom, âge, poids, taille, sexe, objectif) |
| DELETE | `/api/clients/profil` | Supprimer le compte (version basique sans confirmation mot de passe) |

Note : La suppression sécurisée avec confirmation du mot de passe est disponible via `DELETE /api/auth/account` dans AuthController.

---

### 3.3 Package `Entity`

#### Client.java

Entité JPA mappée sur la table `client` de la base de données MySQL. Contient les champs suivants :

**Champs de base :**

| Champ | Colonne DB | Type Java | Contraintes |
|---|---|---|---|
| `id` | id | Integer | Clé primaire, auto-incrémentée |
| `nom` | nom | String | Non null, max 30 caractères |
| `prenom` | prenom | String | Non null, max 30 caractères |
| `email` | email | String | Non null, max 50, unique |
| `numTel` | num_tel | String | Max 8 caractères, nullable |
| `motDePasse` | mot_de_passe | String | Non null, max 255 (hash BCrypt) |
| `age` | age | Integer | Nullable |
| `sexe` | sexe | Sexe (enum) | Enum STRING |
| `poids` | poids | BigDecimal | Précision 5, échelle 2 |
| `taille` | taille | BigDecimal | Précision 3, échelle 2 |
| `dateCreation` | date_creation | LocalDateTime | Non null |
| `objectif` | objectif | Objectif (enum) | Enum STRING |

**Champs de sécurité (ajoutés) :**

| Champ | Colonne DB | Type Java | Rôle |
|---|---|---|---|
| `emailVerifie` | email_verifie | Boolean | Non null, défaut false. Indique si l'email est vérifié |
| `tokenVerification` | token_verification | String | Token UUID pour vérifier l'email ou confirmer un changement d'email |
| `tokenVerificationExpiration` | token_verification_expiration | LocalDateTime | Date d'expiration du token de vérification (24h) |
| `googleId` | google_id | String | Identifiant unique Google (sub). Unique. Null si pas de compte Google |
| `resetToken` | reset_token | String | Token UUID pour la réinitialisation du mot de passe |
| `resetTokenExpiration` | reset_token_expiration | LocalDateTime | Date d'expiration du token de reset (15 min) |
| `nouvelEmail` | nouvel_email | String | Email temporaire en attente de confirmation lors d'un changement |

**Énumérations internes :**
- `Sexe` : HOMME, FEMME
- `Objectif` : perdre_poids, gagne_poids, maintenir_masse, ameliorer_condition

---

### 3.4 Package `Repository`

#### ClientRepository.java

Interface Spring Data JPA qui étend `JpaRepository<Client, Integer>`. Fournit les méthodes de recherche automatiques :

| Méthode | Type de retour | Rôle |
|---|---|---|
| `findByEmail(String email)` | `Optional<Client>` | Rechercher un client par son email |
| `existsByEmail(String email)` | `boolean` | Vérifier si un email existe déjà |
| `existsByNumTel(String numTel)` | `boolean` | Vérifier si un numéro de téléphone existe déjà |
| `findByTokenVerification(String token)` | `Optional<Client>` | Rechercher par token de vérification d'email |
| `findByResetToken(String token)` | `Optional<Client>` | Rechercher par token de réinitialisation |
| `findByGoogleId(String googleId)` | `Optional<Client>` | Rechercher par identifiant Google |
| `existsByGoogleId(String googleId)` | `boolean` | Vérifier si un identifiant Google existe |

Les méthodes `findById`, `save`, `delete`, `findAll` sont héritées de `JpaRepository`.

---

### 3.5 Package `Service`

#### EmailService.java

Service responsable de l'envoi des emails via `JavaMailSender`. Trois méthodes :

| Méthode | Destinataire | Sujet | Rôle |
|---|---|---|---|
| `envoyerEmailVerification(email, token)` | Email du nouveau client | "Vérifiez votre adresse email" | Envoie un lien de vérification valide 24h |
| `envoyerEmailResetPassword(email, token)` | Email du client | "Réinitialisation de votre mot de passe" | Envoie un lien de reset valide 15 min |
| `envoyerEmailChangementEmail(nouvelEmail, token)` | Nouvel email | "Confirmez votre nouvelle adresse email" | Envoie un lien de confirmation valide 24h |

Configuration injectée via `@Value` :
- `app.url` — URL de base pour construire les liens dans les emails
- `spring.mail.username` — Adresse email expéditeur

#### ClientService.java

Service de logique métier pour la gestion des clients. Méthodes :

| Méthode | Rôle |
|---|---|
| `getAllClients()` | Récupérer tous les clients |
| `getClientById(Integer id)` | Récupérer un client par son ID |
| `getClientByEmail(String email)` | Récupérer un client par son email |
| `saveClient(Client client)` | Enregistrer ou mettre à jour un client |
| `updateClient(Integer id, Client details)` | Modifier un client |
| `deleteClient(Integer id)` | Supprimer un client |

---

### 3.6 Package `dto`

Contient les objets de transfert de données (Data Transfer Objects) utilisés pour les requêtes entrantes.

| Classe | Champs | Utilisé par |
|---|---|---|
| `LoginRequest` | email, motDePasse | POST /api/auth/login |
| `RegisterRequest` | nom, prenom, email, numTel, motDePasse, age, sexe, objectif, poids, taille | POST /api/auth/register, PUT /api/clients/profil |
| `GoogleLoginRequest` | idToken | POST /api/auth/google |
| `ForgotPasswordRequest` | email | POST /api/auth/forgot-password |
| `ResetPasswordRequest` | token, nouveauMotDePasse | POST /api/auth/reset-password |
| `VerifyEmailRequest` | token | POST /api/auth/verify-email, POST /api/auth/verify-new-email |
| `ChangeEmailRequest` | nouvelEmail, motDePasse | POST /api/auth/change-email |
| `DeleteAccountRequest` | motDePasse | DELETE /api/auth/account |

---

## 4. Modèle de données — Entité Client

### Schéma de la table `client`

```sql
CREATE TABLE client (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    nom             VARCHAR(30)  NOT NULL,
    prenom          VARCHAR(30)  NOT NULL,
    email           VARCHAR(50)  NOT NULL UNIQUE,
    num_tel         VARCHAR(8),
    mot_de_passe    VARCHAR(255) NOT NULL,
    age             INT,
    sexe            VARCHAR(255),
    poids           DECIMAL(5,2),
    taille          DECIMAL(3,2),
    date_creation   DATETIME     NOT NULL,
    objectif        VARCHAR(255),
    email_verifie           BOOLEAN     NOT NULL DEFAULT FALSE,
    token_verification      VARCHAR(255),
    token_verification_expiration DATETIME,
    google_id               VARCHAR(255) UNIQUE,
    reset_token             VARCHAR(255),
    reset_token_expiration  DATETIME,
    nouvel_email            VARCHAR(50)
);
```

> **Important :** Si la base existe déjà, exécuter ces requêtes pour ajouter les nouvelles colonnes et rendre `num_tel` nullable (nécessaire pour les utilisateurs Google qui n'ont pas de numéro de téléphone) :

```sql
ALTER TABLE client MODIFY COLUMN num_tel VARCHAR(8) NULL;
ALTER TABLE client ADD COLUMN email_verifie BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE client ADD COLUMN token_verification VARCHAR(255);
ALTER TABLE client ADD COLUMN token_verification_expiration DATETIME;
ALTER TABLE client ADD COLUMN google_id VARCHAR(255) UNIQUE;
ALTER TABLE client ADD COLUMN reset_token VARCHAR(255);
ALTER TABLE client ADD COLUMN reset_token_expiration DATETIME;
ALTER TABLE client ADD COLUMN nouvel_email VARCHAR(50);
```

---

## 5. API Authentification (AuthController)

Tous les endpoints sont préfixés par `/api/auth`.

### 5.1 Inscription

**POST /api/auth/register**

Inscrit un nouvel utilisateur. Valide tous les champs, vérifie l'unicité de l'email et du numéro de téléphone, génère un token de vérification d'email et envoie un email de confirmation.

**Requête :**
```json
{
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "email": "mohamed@example.com",
  "numTel": "12345678",
  "motDePasse": "Securise12!",
  "age": 25,
  "sexe": "HOMME",
  "poids": 70.00,
  "taille": 1.75,
  "objectif": "perdre_poids"
}
```

**Réponses :**

| Code | Cas | Message |
|---|---|---|
| 201 | Inscription réussie | "Inscription réussie. Bienvenue Mohamed ! Un email de vérification a été envoyé à mohamed@example.com." |
| 400 | Email invalide | "Veuillez saisir une adresse email valide." |
| 400 | Mot de passe faible | "Le mot de passe doit contenir 8 à 12 caractères, une majuscule, une minuscule, un chiffre et un symbole." |
| 400 | Numéro invalide | "Le numéro de téléphone doit contenir 8 chiffres." |
| 400 | Âge invalide | "L'âge doit être compris entre 18 et 100 ans." |
| 409 | Email déjà utilisé | "Cette adresse email est déjà utilisée." |
| 409 | Téléphone déjà utilisé | "Ce numéro de téléphone est déjà utilisé." |

**Règles de validation du mot de passe :** 8 à 12 caractères, au moins une majuscule, une minuscule, un chiffre et un symbole.

**Règles de validation de l'email :** format regex `^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`

---

### 5.2 Connexion classique

**POST /api/auth/login**

Connecte un utilisateur avec email et mot de passe. Crée une session HTTP.

**Requête :**
```json
{
  "email": "mohamed@example.com",
  "motDePasse": "Securise12!"
}
```

**Réponse 200 (succès) :**
```json
{
  "message": "Connexion réussie.",
  "id": 1,
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "email": "mohamed@example.com",
  "objectif": "perdre_poids",
  "emailVerifie": false
}
```

**Réponses d'erreur :**

| Code | Cas | Message |
|---|---|---|
| 400 | Champs vides | "Veuillez saisir votre email et votre mot de passe." |
| 401 | Identifiants incorrects | "Email ou mot de passe incorrect." |

Le champ `emailVerifie` dans la réponse permet à l'app Android de savoir si l'utilisateur doit vérifier son email et d'afficher une bannière ou un message accordingly.

---

### 5.3 Connexion Google (détaillée)

**POST /api/auth/google**

Permet à un utilisateur de se connecter ou de s'inscrire avec son compte Google. L'application Android obtient un jeton ID Google (ID Token) via Google Sign-In et l'envoie au backend.

**Requête :**
```json
{
  "idToken": "eyJhbGciOiJSUzI1NiIs... (jeton ID Google)"
}
```

**Réponse 200 (succès) :**
```json
{
  "message": "Connexion réussie.",
  "id": 1,
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "email": "mohamed@gmail.com",
  "objectif": null,
  "emailVerifie": true,
  "nouveau": false
}
```

Si c'est une première inscription via Google, le champ `nouveau` est `true` et le message est "Inscription réussie. Bienvenue Mohamed !".

#### Fonctionnement détaillé du flux Google

```
Application Android                Backend Spring Boot              Serveurs Google
       |                                  |                              |
       |  1. Google Sign-In               |                              |
       |  (obtient idToken)               |                              |
       |                                  |                              |
       |  2. POST /api/auth/google        |                              |
       |  { idToken: "..." }              |                              |
       |--------------------------------->|                              |
       |                                  |  3. Vérifier le jeton        |
       |                                  |  GET tokeninfo?id_token=...  |
       |                                  |----------------------------->|
       |                                  |                              |
       |                                  |  4. Réponse JSON             |
       |                                  |  { sub, email, email_verified,|
       |                                  |    given_name, family_name } |
       |                                  |<-----------------------------|
       |                                  |                              |
       |                                  |  5. Vérifier audience (aud)  |
       |                                  |     == app.google.client-id  |
       |                                  |  Vérifier email_verified=true |
       |                                  |                              |
       |                                  |  6. Rechercher par googleId  |
       |                                  |     → trouvé ? connexion     |
       |                                  |     → sinon, par email ?      |
       |                                  |       → lier le googleId     |
       |                                  |       → sinon, créer compte  |
       |                                  |                              |
       |  7. Réponse JSON                 |                              |
       |  { message, id, nom, prenom,     |                              |
       |    email, emailVerifie, nouveau }|                              |
       |<---------------------------------|                              |
```

#### Étapes détaillées :

1. **Obtention du jeton côté Android** : L'app utilise Google Sign-In (GoogleSignInOptions) pour obtenir un `idToken`.

2. **Envoi au backend** : L'app envoie le `idToken` au endpoint `POST /api/auth/google`.

3. **Vérification du jeton** : Le backend appelle l'API Google `https://oauth2.googleapis.com/tokeninfo?id_token={idToken}` via `java.net.http.HttpClient`. Google renvoie un JSON contenant :
   - `sub` : identifiant unique Google de l'utilisateur
   - `email` : adresse email Google
   - `email_verified` : "true" si Google a vérifié cet email
   - `given_name` : prénom
   - `family_name` : nom de famille
   - `aud` : audience (doit correspondre au client ID de l'app)

4. **Contrôles de sécurité** :
   - Le code HTTP de Google doit être 200
   - `aud` doit correspondre à `app.google.client-id` (si configuré)
   - `email_verified` doit être "true"

5. **Logique de création/connexion** (3 cas) :
   - **Cas A** : Un client avec ce `googleId` existe déjà → connexion directe, `nouveau = false`
   - **Cas B** : Aucun client avec ce `googleId`, mais un client avec cet `email` existe → on lie le `googleId` au compte existant, on marque `emailVerifie = true`, `nouveau = false`
   - **Cas C** : Aucun client avec ce `googleId` ni cet `email` → création d'un nouveau compte avec les infos Google, `emailVerifie = true`, `nouveau = true`

6. **Création de session** : L'identifiant du client est stocké dans `HttpSession` sous la clé `clientId`.

7. **Particularités des comptes Google** :
   - Le mot de passe est un UUID aléatoire encodé en BCrypt → l'utilisateur ne peut pas se connecter par la voie classique
   - `emailVerifie = true` car Google a déjà vérifié l'email
   - Les champs `numTel`, `age`, `sexe`, `poids`, `taille`, `objectif` sont null → l'app Android doit proposer à l'utilisateur de compléter son profil (le champ `nouveau = true` l'indique)

---

### 5.4 Déconnexion

**POST /api/auth/logout**

Invalide la session HTTP en cours.

**Réponse 200 :**
```json
{
  "message": "Déconnexion réussie."
}
```

---

### 5.5 Vérification de l'email

Deux endpoints pour vérifier l'email : un POST (pour les appels API depuis Android) et un GET (pour les liens cliqués depuis l'email).

**POST /api/auth/verify-email**
```json
{
  "token": "uuid-token-de-verification"
}
```

**GET /api/auth/verify-email?token=uuid-token-de-verification**

(Le token est extrait de l'URL contenue dans l'email de vérification)

**Réponses :**

| Code | Cas | Message |
|---|---|---|
| 200 | Email vérifié | "Votre adresse email a été vérifiée avec succès." |
| 400 | Token vide | "Le token est obligatoire." |
| 404 | Token introuvable | "Token de vérification invalide." |
| 410 | Token expiré (24h) | "Le token de vérification a expiré." |

Après vérification réussie : `emailVerifie = true`, le token et son expiration sont effacés de la base.

---

### 5.6 Renvoi de l'email de vérification

**POST /api/auth/resend-verification**

Renvoie un nouvel email de vérification si l'email n'est pas encore vérifié.

**Requête :**
```json
{
  "email": "mohamed@example.com"
}
```

**Réponse 200 (toujours le même message, par sécurité) :**
```json
{
  "message": "Si cette adresse email existe et n'est pas encore vérifiée, un nouvel email de vérification a été envoyé."
}
```

Le message est identique que l'email existe ou non, pour éviter la divulgation d'informations (énumération d'utilisateurs).

---

### 5.7 Mot de passe oublié (détaillé)

**POST /api/auth/forgot-password**

Déclenche l'envoi d'un email de réinitialisation. L'utilisateur fournit son adresse email. Si le compte existe, un token de réinitialisation est généré (UUID), stocké dans la base avec une expiration de 15 minutes, et un email contenant un lien de reset est envoyé.

**Requête :**
```json
{
  "email": "mohamed@example.com"
}
```

**Réponse 200 (toujours le même message, par sécurité) :**
```json
{
  "message": "Si cette adresse email est associée à un compte, un email de réinitialisation a été envoyé."
}
```

#### Fonctionnement détaillé du flux "Mot de passe oublié"

```
Application Android              Backend Spring Boot            Service Email
       |                                |                            |
       | 1. Saisit son email            |                            |
       |                                |                            |
       | 2. POST /api/auth/forgot-password                           |
       |    { email: "..." }           |                            |
       |------------------------------->|                            |
       |                                |                            |
       |                                | 3. findByEmail(email)      |
       |                                |    → trouvé ? générer token |
       |                                |    → resetToken = UUID      |
       |                                |    → expiration = now+15min |
       |                                |    → sauvegarder en base    |
       |                                |                            |
       |                                | 4. Envoyer email            |
       |                                |----------------------------->|
       |                                |    Sujet: "Réinitialisation" |
       |                                |    Lien: .../reset-password  |
       |                                |         ?token=UUID         |
       |                                |                            |
       | 5. Réponse 200 (même message)  |                            |
       |<-------------------------------|                            |
       |                                |                            |
       | 6. Utilisateur reçoit l'email  |                            |
       |    clique sur le lien           |                            |
       |    ou l'app extrait le token    |                            |
       |                                |                            |
       | 7. POST /api/auth/reset-password                             |
       |    { token: "UUID",            |                            |
       |      nouveauMotDePasse: "..." }|                            |
       |------------------------------->|                            |
       |                                |                            |
       |                                | 8. Vérifier token          |
       |                                |    findByResetToken(token)  |
       |                                |    → non expiré ?           |
       |                                |    → valider mot de passe   |
       |                                |    → encoder en BCrypt      |
       |                                |    → sauvegarder            |
       |                                |    → effacer token          |
       |                                |                            |
       | 9. Réponse 200                  |                            |
       |<-------------------------------|                            |
```

#### Points de sécurité :
- Le token est un UUID aléatoire (impossible à deviner)
- Le token expire après **15 minutes**
- L'email envoyé contient un lien avec le token en paramètre
- La réponse est identique que l'email existe ou non (anti-énumération)
- Le token est effacé de la base après usage (usage unique)

---

### 5.8 Réinitialisation du mot de passe (détaillé)

Deux endpoints : un GET pour vérifier la validité du token (quand l'utilisateur clique sur le lien dans l'email) et un POST pour effectuer la réinitialisation.

**GET /api/auth/reset-password?token=uuid-token**

Vérifie que le token est valide et non expiré. Ne modifie pas le mot de passe.

**Réponses GET :**

| Code | Cas | Message |
|---|---|---|
| 200 | Token valide | "Token valide. Vous pouvez définir votre nouveau mot de passe." + `tokenValide: true` |
| 404 | Token introuvable | "Token de réinitialisation invalide." |
| 410 | Token expiré | "Le token de réinitialisation a expiré." |

**POST /api/auth/reset-password**

Effectue la réinitialisation avec le nouveau mot de passe.

**Requête :**
```json
{
  "token": "uuid-token-de-reset",
  "nouveauMotDePasse": "NouveauMdp12!"
}
```

**Réponses POST :**

| Code | Cas | Message |
|---|---|---|
| 200 | Succès | "Votre mot de passe a été réinitialisé avec succès." |
| 400 | Token vide | "Le token est obligatoire." |
| 400 | Mot de passe faible | "Le mot de passe doit contenir 8 à 12 caractères..." |
| 404 | Token introuvable | "Token de réinitialisation invalide." |
| 410 | Token expiré (15 min) | "Le token de réinitialisation a expiré." |

Après réinitialisation réussie : le mot de passe est encodé en BCrypt et sauvegardé, le token et son expiration sont effacés (usage unique).

---

### 5.9 Changement d'adresse email

**POST /api/auth/change-email**

Demande un changement d'adresse email. Nécessite une session active. L'utilisateur fournit son nouvel email et son mot de passe actuel pour confirmer son identité. Le nouvel email n'est pas appliqué immédiatement : il est stocké dans le champ `nouvelEmail` et un email de confirmation est envoyé à la nouvelle adresse.

**Requête :**
```json
{
  "nouvelEmail": "nouveau@example.com",
  "motDePasse": "Securise12!"
}
```

**Réponses :**

| Code | Cas | Message |
|---|---|---|
| 200 | Email de confirmation envoyé | "Un email de confirmation a été envoyé à nouveau@example.com. Veuillez confirmer votre nouvelle adresse." |
| 400 | Email invalide | "Veuillez saisir une adresse email valide." |
| 400 | Même email actuel | "C'est déjà votre adresse email actuelle." |
| 401 | Non connecté | "Veuillez vous connecter." |
| 401 | Mot de passe incorrect | "Mot de passe incorrect." |
| 404 | Compte introuvable | "Compte introuvable." |
| 409 | Email déjà utilisé | "Cette adresse email est déjà utilisée." |
| 500 | Erreur d'envoi email | "Impossible d'envoyer l'email de confirmation. Veuillez réessayer." |

---

### 5.10 Confirmation du nouvel email

Deux endpoints : POST (pour les appels API) et GET (pour les liens email).

**POST /api/auth/verify-new-email**
```json
{
  "token": "uuid-token-de-verification"
}
```

**GET /api/auth/verify-new-email?token=uuid-token-de-verification**

**Réponses :**

| Code | Cas | Message |
|---|---|---|
| 200 | Email modifié | "Votre adresse email a été modifiée avec succès." |
| 400 | Aucun changement en cours | "Aucun changement d'email en cours." |
| 404 | Token invalide | "Token de vérification invalide." |
| 410 | Token expiré (24h) | "Le token de vérification a expiré." |
| 409 | Email pris entre-temps | "Cette adresse email est déjà utilisée." |

Après confirmation : l'ancien email est remplacé par le nouveau, `emailVerifie = true`, `nouvelEmail` et le token sont effacés.

---

### 5.11 Suppression sécurisée du compte

**DELETE /api/auth/account**

Supprime le compte de l'utilisateur connecté après confirmation du mot de passe. La session est invalidée après suppression.

**Requête :**
```json
{
  "motDePasse": "Securise12!"
}
```

**Réponses :**

| Code | Cas | Message |
|---|---|---|
| 200 | Compte supprimé | "Votre compte a été supprimé avec succès." |
| 400 | Mot de passe vide | "Le mot de passe est obligatoire pour supprimer votre compte." |
| 401 | Non connecté | "Veuillez vous connecter." |
| 401 | Mot de passe incorrect | "Mot de passe incorrect." |
| 404 | Compte introuvable | "Compte introuvable." |

---

## 6. API Client (ClientController)

Préfixé par `/api/clients`. Géré par la collègue.

### PUT /api/clients/profil

Modifie le profil du client connecté (nom, prénom, âge, poids, taille, sexe, objectif). Ne modifie pas l'email ni le numéro de téléphone.

### DELETE /api/clients/profil

Supprime le compte du client connecté (version basique sans confirmation de mot de passe). La version sécurisée est sur `DELETE /api/auth/account`.

---

## 7. Service Email (EmailService)

Le service `EmailService` utilise `JavaMailSender` de Spring Boot pour envoyer trois types d'emails :

### Email de vérification d'email
- **Déclenché par** : Inscription (`POST /api/auth/register`) ou renvoi (`POST /api/auth/resend-verification`)
- **Destinataire** : Email du nouveau client
- **Contenu** : Lien de vérification `appUrl/api/auth/verify-email?token={token}`
- **Validité** : 24 heures

### Email de réinitialisation du mot de passe
- **Déclenché par** : `POST /api/auth/forgot-password`
- **Destinataire** : Email du client
- **Contenu** : Lien de réinitialisation `appUrl/api/auth/reset-password?token={token}`
- **Validité** : 15 minutes

### Email de changement d'email
- **Déclenché par** : `POST /api/auth/change-email`
- **Destinataire** : Nouvel email (pas l'ancien)
- **Contenu** : Lien de confirmation `appUrl/api/auth/verify-new-email?token={token}`
- **Validité** : 24 heures

---

## 8. Service Client (ClientService)

Service de logique métier pour les opérations CRUD sur les clients. Utilisé par `ClientController`.

| Méthode | Rôle |
|---|---|
| `getAllClients()` | Liste tous les clients |
| `getClientById(Integer id)` | Récupère un client par ID |
| `getClientByEmail(String email)` | Récupère un client par email |
| `saveClient(Client client)` | Enregistre ou met à jour |
| `updateClient(Integer id, Client details)` | Modifie un client |
| `deleteClient(Integer id)` | Supprime un client |

---

## 9. Configuration (application.properties)

```properties
# Base de données MySQL
spring.datasource.url=jdbc:mysql://localhost:3306/projetIntegration
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA / Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Serveur
server.port=8081
spring.main.web-application-type=servlet

# Configuration email (SMTP Gmail)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=votre.email@gmail.com
spring.mail.password=votre-mot-de-passe-application
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# Configuration de l'application
app.url=http://10.0.2.2:8081
app.google.client-id=votre-google-client-id
```

### Paramètres à configurer

| Paramètre | Description | Où le trouver |
|---|---|---|
| `spring.mail.username` | Email Gmail expéditeur | Votre compte Gmail |
| `spring.mail.password` | Mot de passe d'application Gmail | Google Account → Sécurité → Mots de passe d'application |
| `app.url` | URL de base du backend | `http://10.0.2.2:8081` pour l'émulateur Android, `http://IP:8081` pour un appareil physique |
| `app.google.client-id` | ID client OAuth2 Google | Google Cloud Console → Credentials → OAuth 2.0 Client ID |

> **Note sur `app.url`** : `10.0.2.2` est l'alias IP permettant à l'émulateur Android d'accéder au localhost de la machine hôte. Pour un appareil physique, utilisez l'adresse IP locale de votre PC (ex: `http://192.168.1.100:8081`).

---

## 10. Sécurité et bonnes pratiques

### Mots de passe
- Encodage avec **BCryptPasswordEncoder** (jamais stocké en clair)
- Validation : 8 à 12 caractères, majuscule, minuscule, chiffre, symbole

### Tokens
- Tokens de vérification et de reset générés via `UUID.randomUUID()` (impossibles à deviner)
- Tokens à usage unique (effacés après utilisation)
- Expiration : 24h pour la vérification d'email, 15 min pour le reset de mot de passe

### Anti-énumération
- `forgot-password` et `resend-verification` retournent toujours le même message, que l'email existe ou non, pour empêcher un attaquant de deviner quels emails sont enregistrés

### Connexion Google
- Le jeton ID Google est vérifié côté serveur via l'API Google tokeninfo
- L'audience (`aud`) est comparée au client ID configuré
- L'email doit être vérifié par Google (`email_verified: true`)

### Sessions
- Authentification par session HTTP (HttpSession)
- L'identifiant du client est stocké dans `session.getAttribute("clientId")`
- Les endpoints protégés vérifient la présence de la session

### Suppression de compte
- Le mot de passe doit être confirmé avant suppression (`DELETE /api/auth/account`)
- La session est invalidée après suppression

---

## 11. Installation et démarrage

### Prérequis
- Java 21 (JDK)
- MySQL
- Maven (ou utiliser le wrapper `mvnw` inclus)

### Étapes

1. **Créer la base de données MySQL :**
```sql
CREATE DATABASE projetIntegration;
```

2. **Configurer `application.properties`** avec vos identifiants MySQL et Gmail.

3. **Mettre à jour la table `client`** avec les nouvelles colonnes (voir section 4).

4. **Compiler et lancer :**
```bash
# Windows
mvnw.cmd spring-boot:run

# Linux/Mac
./mvnw spring-boot:run
```

5. **Vérifier que le serveur démarre :**
```
GET http://localhost:8081/
→ "Application Suivie Nutritionnelle Fitness fonctionne !"
```

---

## 12. Intégration Android Kotlin

### Endpoints consommables par l'app Android

| Fonctionnalité | Méthode | Endpoint | Auth requise |
|---|---|---|---|
| Inscription | POST | /api/auth/register | Non |
| Connexion | POST | /api/auth/login | Non |
| Connexion Google | POST | /api/auth/google | Non |
| Déconnexion | POST | /api/auth/logout | Oui (session) |
| Vérifier email | POST | /api/auth/verify-email | Non |
| Renvoyer vérification | POST | /api/auth/resend-verification | Non |
| Mot de passe oublié | POST | /api/auth/forgot-password | Non |
| Réinitialiser mdp | POST | /api/auth/reset-password | Non |
| Changer email | POST | /api/auth/change-email | Oui (session) |
| Confirmer nouvel email | POST | /api/auth/verify-new-email | Non |
| Supprimer compte | DELETE | /api/auth/account | Oui (session) |
| Modifier profil | PUT | /api/clients/profil | Oui (session) |

### Gestion de session

Le backend utilise des sessions HTTP. L'app Android doit :
1. Utiliser un `OkHttpClient` avec un `CookieJar` pour conserver le cookie de session (JSESSIONID)
2. Appeler `POST /api/auth/login` ou `POST /api/auth/google` pour créer la session
3. Inclure le cookie dans les requêtes suivantes vers les endpoints protégés
4. Appeler `POST /api/auth/logout` pour terminer la session

### Connexion Google côté Android

1. Configurer Google Sign-In dans `build.gradle` :
```kotlin
implementation("com.google.android.gms:play-services-auth:20.7.0")
```

2. Obtenir le jeton ID :
```kotlin
val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
    .requestIdToken("votre-google-client-id")
    .requestEmail()
    .build()

val googleSignInClient = GoogleSignIn.getClient(context, gso)
// Lancer le flow de connexion, récupérer idToken depuis le résultat
```

3. Envoyer le jeton au backend :
```kotlin
val request = GoogleLoginRequest(idToken = idToken)
// POST /api/auth/google avec le corps JSON
```

4. Si `nouveau == true`, rediriger vers l'écran de complétion de profil

### Base URL

- Émulateur Android : `http://10.0.2.2:8081`
- Appareil physique : `http://<IP_LOCALE>:8081`

---

## Résumé des User Stories implémentées

| User Story | Endpoints | Statut |
|---|---|---|
| Inscription par email | POST /api/auth/register | ✅ Implémenté |
| Connexion classique | POST /api/auth/login | ✅ Implémenté |
| Connexion Google | POST /api/auth/google | ✅ Implémenté |
| Message de bienvenue | Inclus dans la réponse de register/google | ✅ Implémenté |
| Mot de passe oublié | POST /api/auth/forgot-password + POST /api/auth/reset-password | ✅ Implémenté |
| Vérification email à l'inscription | POST /api/auth/verify-email + GET /api/auth/verify-email | ✅ Implémenté |
| Confirmation changement d'email | POST /api/auth/change-email + POST /api/auth/verify-new-email | ✅ Implémenté |
| Suppression sécurisée du compte | DELETE /api/auth/account | ✅ Implémenté |

---

## Suivi sportif utilisateur et statistiques — espace client (US19 / US20 / US22 / US37 / US38)

### Table `activite` (nouvelle — créée par Hibernate)

Journal des activités saisies par le client lui-même (distinct de `seance`, programme créé par un professionnel) :

| Champ | Colonne | Type | Rôle |
|---|---|---|---|
| `client` | `client_id` | FK → client | Auteur de l'activité |
| `exercice` | `exercice_id` | FK → exercice (nullable) | Exercice de la bibliothèque si référencé |
| `nom` | `nom` | VARCHAR(100) | Libellé (nom de l'exercice ou saisie libre) |
| `dateActivite` | `date_activite` | DATETIME | Date de réalisation |
| `dureeMinutes` | `duree_minutes` | INT (> 0) | Durée en minutes |
| `intensite` | `intensite` | FAIBLE / MODEREE / ELEVEE | Intensité déclarée |
| `calories` | `calories` | DECIMAL(7,2) | Calories dépensées estimées |

**Estimation calorique** (formule ACSM) : `kcal/min = MET x 3,5 x poids(kg) / 200`, avec MET = 3 (FAIBLE), 5 (MODEREE), 8 (ELEVEE). Le calcul utilise le poids courant du profil client et est **recalculé à chaque création/modification**.

### Endpoints (session client requise — `clientId`)

| Action | Méthode | URL | Corps / paramètres |
|---|---|---|---|
| Catalogue d'exercices filtrable (US19) | GET | `/api/clients/exercices` | `?search=squat&niveau=debutant` ; chaque fiche inclut `kcalReference30min` (30 min à 70 kg) |
| Enregistrer une activité (US20) | POST | `/api/clients/activites` | `{ "nom"?, "exerciceId"?, "date"? ("AAAA-MM-JJ"), "dureeMinutes", "intensite": "FAIBLE|MODEREE|ELEVEE" }` → 201 avec calories estimées |
| Modifier une activité (US20) | PUT | `/api/clients/activites/{id}` | Champs optionnels ; les champs absents sont conservés ; calories recalculées |
| Supprimer une activité (US20) | DELETE | `/api/clients/activites/{id}` | — |
| Historique sportif (US22) | GET | `/api/clients/activites` | `?debut=AAAA-MM-JJ&fin=AAAA-MM-JJ` ; tri du plus récent au plus ancien ; totaux minutes/calories |
| Saisir une mesure de poids datée | POST | `/api/clients/poids` | `{ "poids": 72.5, "date"?, "note"? }` → alimente la courbe et met à jour le profil |
| Courbe de poids (US37) | GET | `/api/clients/statistiques/poids` | `?jours=30` → `[{ date, poids }]` chronologique |
| Barres calories/jour (US37) | GET | `/api/clients/statistiques/calories` | `?jours=30` → `[{ date, calories }]` (dépenses sportives ; les calories consommées suivront le journal alimentaire US8) |
| Statistiques complètes (US37) | GET | `/api/clients/statistiques` | `?jours=30` → objectif, poids actuel, courbe, barres, totaux sportifs |
| Historique des progrès (US38) | GET | `/api/clients/historique` | `?debut&fin` → poids + objectifs + activités consolidés sur la période |
| Comparaison de deux périodes (US38) | GET | `/api/clients/progres/comparaison` | `?p1debut&p1fin&p2debut&p2fin` → poids début/fin/variation, activités, minutes, calories, changements d'objectif par période |

Codes d'erreur : `400` (durée ≤ 0, intensité invalide, dates invalides ou futures, poids hors 20–350), `401` (non connecté), `404` (activité/exercice/client introuvable — une activité n'est modifiable/supprimable que par son propriétaire).
