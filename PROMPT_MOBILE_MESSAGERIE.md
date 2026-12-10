# Prompt — Module Messagerie Client (Android Kotlin)

## Contexte du projet

Application Android de suivi nutritionnel et fitness.
Backend : **Spring Boot 3.5.7 + MySQL**, authentification par **session HTTP** (cookie `JSESSIONID`).
Le client est déjà authentifié dans l'app (session active après login).

---

## Ce qui existe déjà côté backend

### Table `message` (déjà créée en base)

```sql
CREATE TABLE message (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    professionnel_id INT NOT NULL,          -- FK → professionnel.id
    client_id        INT NOT NULL,          -- FK → client.id
    expediteur       VARCHAR(10) NOT NULL,  -- 'PRO' ou 'CLIENT'
    contenu          TEXT NOT NULL,
    date_envoi       DATETIME NOT NULL,
    lu               BOOLEAN NOT NULL DEFAULT FALSE,
    INDEX idx_msg_pro_client (professionnel_id, client_id),
    INDEX idx_msg_date (date_envoi)
);
```

### Modèle de données d'un message (JSON retourné par l'API)

```json
{
  "id": 42,
  "expediteur": "PRO",
  "contenu": "Bonjour, voici vos recommandations pour cette semaine.",
  "dateEnvoi": "2026-11-13T10:30:00",
  "lu": false,
  "proId": 3,
  "clientId": 7
}
```

---

## Endpoints API disponibles (côté client)

**Base URL :** `http://10.0.2.2:8081` (émulateur) ou `http://<IP_LAN>:8081` (appareil physique)

**Authentification :** Cookie de session `JSESSIONID` envoyé automatiquement avec `withCredentials = true` ou via `CookieJar` dans OkHttp.

---

### 1. Récupérer la liste des professionnels liés au client

Avant d'ouvrir une conversation, le client doit savoir quels professionnels le suivent (nutritionniste et/ou coach). Utilise l'endpoint de profil existant pour obtenir les IDs des pros :

```
GET /api/pro/clients
```

> Ce endpoint est côté pro. Du côté client, utilise les données de session.
> **Solution recommandée :** au moment du login du client (`POST /api/auth/login`), la réponse contient l'`id` du client. Utilise ensuite le endpoint suivant pour récupérer les conversations actives.

---

### 2. Récupérer l'historique d'une conversation avec un professionnel

```
GET /api/client/messages/{proId}
```

**Paramètre :** `proId` = identifiant du professionnel (nutritionniste ou coach)

**Session requise :** `clientId` dans la session HTTP

**Réponse 200 :**
```json
[
  {
    "id": 1,
    "expediteur": "PRO",
    "contenu": "Bonjour ! Voici votre plan pour cette semaine.",
    "dateEnvoi": "2026-11-10T09:00:00",
    "lu": true,
    "proId": 3,
    "clientId": 7
  },
  {
    "id": 2,
    "expediteur": "CLIENT",
    "contenu": "Merci, j'ai bien reçu le plan !",
    "dateEnvoi": "2026-11-10T09:15:00",
    "lu": true,
    "proId": 3,
    "clientId": 7
  }
]
```

Les messages sont triés du plus ancien au plus récent (ordre chronologique).
Le champ `expediteur` vaut `"PRO"` si le professionnel a envoyé le message, `"CLIENT"` si c'est le client.

**Codes d'erreur :**
- `401` : client non connecté
- `404` : professionnel introuvable

---

### 3. Envoyer un message à un professionnel

```
POST /api/client/messages/{proId}
Content-Type: application/json
```

**Body :**
```json
{
  "contenu": "Bonjour, j'ai une question sur mon plan alimentaire."
}
```

**Réponse 201 (message créé) :**
```json
{
  "id": 15,
  "expediteur": "CLIENT",
  "contenu": "Bonjour, j'ai une question sur mon plan alimentaire.",
  "dateEnvoi": "2026-11-13T14:22:00",
  "lu": false,
  "proId": 3,
  "clientId": 7
}
```

**Codes d'erreur :**
- `400` : message vide ou dépasse 2000 caractères
- `401` : client non connecté
- `404` : professionnel introuvable

---

### 4. Nombre de messages non lus (badge)

```
GET /api/client/messages/{proId}/nonlus
```

**Réponse 200 :**
```json
{
  "nonLus": 3
}
```

Utilise cette valeur pour afficher un badge sur l'icône de messagerie.

---

## Logique métier à implémenter côté mobile

### Flux général

```
Client ouvre l'app
       │
       ▼
Icône 💬 dans la navigation
       │
       ▼
Écran "Mes conversations"
  ┌────────────────────────────────┐
  │ 🥗 Dr. Ben Ahmed (Nutritionniste)  3 non lus │
  │ 💪 Coach Mariem                    0 non lus │
  └────────────────────────────────┘
       │
       ▼ (clic sur une conversation)
Écran "Chat avec [nom du professionnel]"
  ┌─────────────────────────────────────────┐
  │                                         │
  │  [Pro] Bonjour, voici votre plan...     │
  │                              [Client] Merci ! │
  │  [Pro] N'oubliez pas de boire...        │
  │                                         │
  │  ┌────────────────────────┐  [Envoyer] │
  │  │ Écrire un message...   │            │
  └─────────────────────────────────────────┘
```

### Règles d'affichage des bulles

- Message `expediteur = "PRO"` → bulle à **gauche** (couleur neutre, fond gris clair)
- Message `expediteur = "CLIENT"` → bulle à **droite** (couleur primaire de l'app)
- Afficher la date/heure sous chaque bulle
- Scroll automatique vers le bas à l'ouverture

### Polling pour les nouveaux messages

Pas de WebSocket dans ce backend. Pour recevoir les nouveaux messages en temps réel, utilise un **polling périodique** :

```kotlin
// Recharger les messages toutes les 10 secondes quand la conversation est ouverte
val pollingJob = scope.launch {
    while (isActive) {
        delay(10_000)
        chargerMessages(proId)
    }
}
// Annuler le polling quand l'écran est fermé
override fun onStop() {
    pollingJob.cancel()
}
```

### Marquer les messages comme lus

Les messages sont automatiquement marqués comme lus côté **professionnel** quand il ouvre la conversation (`GET /api/pro/messages/{clientId}` appelle `marquerLusParPro` automatiquement).

Côté **client**, tu dois appeler le endpoint GET pour ouvrir la conversation — le backend n'a pas encore d'endpoint `marquerLusParClient`. Si tu as besoin de cette fonctionnalité, ajoute un endpoint au backend :

```
POST /api/client/messages/{proId}/marquer-lus
```
Et appelle-le à l'ouverture de la conversation.

---

## Structure de données Kotlin recommandée

```kotlin
data class MessageDto(
    val id: Int,
    val expediteur: String,       // "PRO" ou "CLIENT"
    val contenu: String,
    val dateEnvoi: String,        // ISO-8601 : "2026-11-13T14:22:00"
    val lu: Boolean,
    val proId: Int,
    val clientId: Int
)

data class ConversationResume(
    val proId: Int,
    val proNom: String,
    val proType: String,          // "nutritionniste" ou "coach"
    val nonLus: Int,
    val dernierMessage: String?,
    val dateDenier: String?
)

data class EnvoyerMessageRequest(
    val contenu: String
)
```

---

## Comment récupérer les IDs des professionnels du client

Le backend ne fournit pas encore un endpoint `GET /api/client/mes-pros` dédié. Voici deux approches :

### Approche A — Stocker les IDs au moment du login (recommandée)
Quand le client se connecte, l'API de login retourne `id`, `nom`, `prenom`, `email`, `objectif`. Ajoute au backend un endpoint :
```
GET /api/client/professionnels
```
Qui retourne la liste des professionnels liés à ce client via la table `suivi_client` (statut ACTIF).

### Approche B — Utiliser les IDs connus
Si les IDs des professionnels sont déjà stockés localement (par exemple récupérés lors d'une autre requête), utilise-les directement pour appeler les endpoints de messagerie.

**Endpoint suggéré à ajouter au backend :**
```java
// Dans ProController.java ou MessageController.java
@GetMapping("/api/client/professionnels")
public ResponseEntity<?> getMesProfessionnels(HttpSession session) {
    Integer clientId = (Integer) session.getAttribute("clientId");
    // Retourner les pros liés à ce client via suivi_client
    // Ou pour l'instant : retourner tous les pros actifs
}
```

---

## Gestion des notifications push (Firebase FCM)

Pour notifier le client quand le professionnel lui envoie un message, il faut intégrer **Firebase Cloud Messaging (FCM)** :

### Côté Android
1. Intégrer Firebase dans le projet (`google-services.json`)
2. Récupérer le token FCM du device :
```kotlin
FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
    // Envoyer ce token au backend via POST /api/client/fcm-token
    api.saveFcmToken(token)
}
```

### Côté backend (à ajouter)
1. Ajouter une colonne `fcm_token VARCHAR(255)` dans la table `client`
2. Endpoint `POST /api/client/fcm-token` pour sauvegarder le token
3. Dans `MessageController.envoyerMessagePro()`, après avoir sauvegardé le message, envoyer une notification push via l'API FCM

> **Note :** Cette notification push n'est pas encore implémentée côté backend. Pour l'instant, utilise le polling (voir section précédente) comme solution de remplacement.

---

## Exemple d'implémentation OkHttp + Retrofit

### Configuration du client HTTP avec sessions

```kotlin
// Singleton OkHttpClient avec CookieJar pour les sessions
object HttpClient {
    private val cookieJar = object : CookieJar {
        private val store = mutableMapOf<String, List<Cookie>>()
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            store[url.host] = cookies
        }
        override fun loadForRequest(url: HttpUrl): List<Cookie> =
            store[url.host] ?: emptyList()
    }

    val instance: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}
```

### Interface Retrofit pour la messagerie

```kotlin
interface MessageApiService {

    // Récupérer la conversation avec un pro
    @GET("api/client/messages/{proId}")
    suspend fun getConversation(
        @Path("proId") proId: Int
    ): Response<List<MessageDto>>

    // Envoyer un message
    @POST("api/client/messages/{proId}")
    suspend fun envoyerMessage(
        @Path("proId") proId: Int,
        @Body request: EnvoyerMessageRequest
    ): Response<MessageDto>

    // Nombre de messages non lus
    @GET("api/client/messages/{proId}/nonlus")
    suspend fun getNonLus(
        @Path("proId") proId: Int
    ): Response<Map<String, Int>>
}
```

---

## Résumé des endpoints à consommer

| Action | Méthode | URL | Auth |
|---|---|---|---|
| Lire conversation | GET | `/api/client/messages/{proId}` | Session clientId |
| Envoyer message | POST | `/api/client/messages/{proId}` | Session clientId |
| Badge non lus | GET | `/api/client/messages/{proId}/nonlus` | Session clientId |

---

## Points importants

1. **Historique complet** — tous les messages sont conservés en base, pas de suppression. L'historique est affiché du plus ancien au plus récent.

2. **Deux conversations distinctes** — le client peut avoir une conversation avec son nutritionniste ET une avec son coach. Ce sont deux conversations séparées identifiées par `proId` différent.

3. **Champ `expediteur`** — toujours vérifier ce champ pour savoir de quel côté afficher la bulle :
   - `"PRO"` → bulle à gauche (message reçu)
   - `"CLIENT"` → bulle à droite (message envoyé)

4. **Format de date** — `dateEnvoi` est au format ISO-8601 : `"2026-11-13T14:22:00"`. Utilise `LocalDateTime.parse()` ou une bibliothèque comme Gson avec un `TypeAdapter`.

5. **Pas de WebSocket** — utiliser un polling toutes les 10 secondes quand la conversation est ouverte.

6. **Limite** — le message ne peut pas dépasser **2000 caractères**. Afficher un compteur dans l'interface.
