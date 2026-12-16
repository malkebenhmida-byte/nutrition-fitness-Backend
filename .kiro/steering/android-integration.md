---
inclusion: manual
name: android-integration
description: Contrat API backend pour le projet Android Kotlin — décrit tous les endpoints, modèles de données et changements récents à implémenter côté mobile
---

# Contrat d'intégration Backend → Android Kotlin

Ce fichier décrit le backend Spring Boot avec lequel l'application Android doit communiquer.
Utilise-le pour savoir exactement quoi implémenter ou modifier dans le projet mobile.

---

## Informations générales

- **Backend** : Spring Boot 3.5.7, Java 21
- **Base URL émulateur** : `http://10.0.2.2:8081`
- **Base URL appareil physique** : `http://<IP_LAN>:8081`  
- **Authentification** : session HTTP (cookie `JSESSIONID`) — utiliser `OkHttpClient` avec un `CookieJar`
- **Format des dates** : ISO-8601 → `"dateNaissance": "1998-04-15"` (YYYY-MM-DD)
- **Format JSON** : tous les corps de requête et réponses sont en `application/json`

---

## Changements récents du backend à répercuter côté Android

### 1. `age` remplacé par `dateNaissance`

**Avant (ancien backend) :**
```json
{ "age": 25 }
```

**Maintenant :**
```json
{ "dateNaissance": "1998-04-15" }
```

- Partout où l'app envoyait `age`, envoyer `dateNaissance` au format `"YYYY-MM-DD"`
- L'API retourne maintenant **les deux** dans le profil : `dateNaissance` (stocké) et `age` (calculé automatiquement)
- Côté Android, utiliser `LocalDate` ou simplement une `String` pour ce champ

**Endpoints concernés :**
- `POST /api/auth/register`
- `PUT /api/clients/profil`
- `GET /api/clients/profil` (retourne maintenant `dateNaissance` ET `age`)

### 2. Archivage des comptes (suppression douce)

Quand un client supprime son compte, les données ne sont **pas effacées** en base — elles sont archivées.
Le backend marque `archive: true` et anonymise l'email.

**Conséquences côté Android :**
- La suppression fonctionne pareil (même endpoint, même réponse 200)
- Aucun changement d'appel API nécessaire
- Si l'utilisateur essaie de se reconnecter après suppression → il recevra `401` (email anonymisé)

### 3. `emailVerifie` dans les réponses de login

La réponse de `POST /api/auth/login` contient maintenant `emailVerifie: false/true`.
Utiliser ce champ pour afficher une bannière "Vérifiez votre email" si `false`.

---

## Tous les endpoints disponibles

### Authentification (`/api/auth`)

#### POST /api/auth/register — Inscription
```json
// Requête
{
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "email": "mohamed@example.com",
  "numTel": "12345678",
  "motDePasse": "Securise12!",
  "dateNaissance": "1998-04-15",
  "sexe": "HOMME",
  "poids": 70.00,
  "taille": 1.75,
  "objectif": "perdre_poids"
}

// Réponse 201
{
  "message": "Inscription réussie. Bienvenue Mohamed ! ...",
  "id": 1,
  "email": "mohamed@example.com",
  "emailVerifie": false
}
```

Codes d'erreur : `400` (champ invalide), `409` (email ou téléphone déjà utilisé)

Règles mot de passe : 8–12 caractères, 1 majuscule, 1 minuscule, 1 chiffre, 1 symbole

Valeurs `objectif` acceptées : `perdre_poids` | `gagne_poids` | `maintenir_masse` | `ameliorer_condition`

Valeurs `sexe` acceptées : `HOMME` | `FEMME`

---

#### POST /api/auth/login — Connexion classique
```json
// Requête
{ "email": "mohamed@example.com", "motDePasse": "Securise12!" }

// Réponse 200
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

Codes d'erreur : `400` (champs vides), `401` (identifiants incorrects)

> Après un login réussi, le cookie `JSESSIONID` est automatiquement géré par le `CookieJar` d'OkHttp.

---

#### POST /api/auth/google — Connexion Google
```json
// Requête
{ "idToken": "eyJhbGci..." }

// Réponse 200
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

- Si `nouveau == true` → c'est une première inscription via Google → rediriger vers l'écran de complétion de profil
- Si `objectif == null` → le profil est incomplet → proposer de le compléter

**Côté Android, obtenir le `idToken` :**
```kotlin
val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
    .requestIdToken("VOTRE_GOOGLE_CLIENT_ID")
    .requestEmail()
    .build()
// Lancer GoogleSignIn, récupérer account.idToken, l'envoyer au backend
```

---

#### POST /api/auth/logout — Déconnexion
```json
// Pas de corps

// Réponse 200
{ "message": "Déconnexion réussie." }
```

---

#### POST /api/auth/verify-email — Vérifier l'email
```json
// Requête
{ "token": "uuid-recu-par-email" }

// Réponse 200
{ "message": "Votre adresse email a été vérifiée avec succès." }
```

Codes : `404` (token invalide), `410` (token expiré — 24h)

---

#### POST /api/auth/resend-verification — Renvoyer l'email de vérification
```json
// Requête
{ "email": "mohamed@example.com" }

// Réponse 200 (même message que l'email existe ou non)
{ "message": "Si cette adresse email existe..." }
```

---

#### POST /api/auth/forgot-password — Mot de passe oublié
```json
// Requête
{ "email": "mohamed@example.com" }

// Réponse 200 (même message que l'email existe ou non — sécurité)
{ "message": "Si cette adresse email est associée à un compte..." }
```

---

#### GET /api/auth/reset-password?token=xxx — Vérifier un token de reset
```json
// Réponse 200
{ "message": "Token valide.", "tokenValide": true }
```

Codes : `404` (invalide), `410` (expiré — 15 min)

---

#### POST /api/auth/reset-password — Réinitialiser le mot de passe
```json
// Requête
{
  "token": "uuid-recu-par-email",
  "nouveauMotDePasse": "NouveauMdp12!"
}

// Réponse 200
{ "message": "Votre mot de passe a été réinitialisé avec succès." }
```

Codes : `400` (mdp faible), `404` (token invalide), `410` (expiré)

---

#### POST /api/auth/change-email — Demander un changement d'email (session requise)
```json
// Requête
{
  "nouvelEmail": "nouveau@example.com",
  "motDePasse": "Securise12!"
}

// Réponse 200
{ "message": "Un email de confirmation a été envoyé à nouveau@example.com." }
```

Codes : `401` (non connecté ou mdp incorrect), `409` (email déjà utilisé)

---

#### DELETE /api/auth/account — Supprimer le compte (session requise)
```json
// Requête
{ "motDePasse": "Securise12!" }

// Réponse 200
{ "message": "Votre compte a été supprimé avec succès." }
```

Codes : `401` (non connecté ou mdp incorrect)

> Le compte est **archivé** (pas supprimé physiquement). Les données restent
> visibles pour le nutritionniste / coach dans l'interface pro.

---

### Profil client (`/api/clients`) — session requise pour tous

#### GET /api/clients/profil — Consulter le profil
```json
// Réponse 200
{
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "email": "mohamed@example.com",
  "dateNaissance": "1998-04-15",
  "age": 28,
  "poids": 70.00,
  "taille": 1.75,
  "sexe": "HOMME",
  "objectif": "perdre_poids"
}
```

---

#### PUT /api/clients/profil — Modifier le profil
```json
// Requête (même structure que RegisterRequest, sans email ni mot de passe)
{
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "dateNaissance": "1998-04-15",
  "sexe": "HOMME",
  "poids": 72.00,
  "taille": 1.75,
  "objectif": "maintenir_masse"
}

// Réponse 200
{
  "message": "Profil modifié avec succès.",
  "id": 1,
  "nom": "Ben Ali",
  "prenom": "Mohamed",
  "objectif": "maintenir_masse"
}
```

---

#### DELETE /api/clients/profil — Supprimer le compte (sans confirmation mdp)
Préférer `DELETE /api/auth/account` qui demande le mot de passe.

---

## Gestion de la session dans OkHttp

```kotlin
// Singleton OkHttpClient avec CookieJar persistant
val cookieJar = object : CookieJar {
    private val cookieStore = mutableMapOf<String, List<Cookie>>()
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookieStore[url.host] = cookies
    }
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return cookieStore[url.host] ?: emptyList()
    }
}

val client = OkHttpClient.Builder()
    .cookieJar(cookieJar)
    .build()
```

---

## Modèle de données Kotlin suggéré

```kotlin
data class RegisterRequest(
    val nom: String,
    val prenom: String,
    val email: String,
    val numTel: String,
    val motDePasse: String,
    val dateNaissance: String,   // "YYYY-MM-DD"
    val sexe: String,            // "HOMME" ou "FEMME"
    val poids: Double,
    val taille: Double,
    val objectif: String         // "perdre_poids" | "gagne_poids" | "maintenir_masse" | "ameliorer_condition"
)

data class LoginResponse(
    val message: String,
    val id: Int,
    val nom: String,
    val prenom: String,
    val email: String,
    val objectif: String?,
    val emailVerifie: Boolean
)

data class ProfilResponse(
    val nom: String,
    val prenom: String,
    val email: String,
    val dateNaissance: String,   // "YYYY-MM-DD"
    val age: Int,                // calculé par le backend
    val poids: Double,
    val taille: Double,
    val sexe: String,
    val objectif: String?
)
```

---

## Deep link — Réinitialisation du mot de passe

Le backend envoie un email avec un lien `http://.../api/auth/open-app?token=xxx`
qui redirige vers `nutritionapp://reset-password?token=xxx`.

Configurer le deep link dans `AndroidManifest.xml` :
```xml
<intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="nutritionapp" android:host="reset-password" />
</intent-filter>
```

Dans l'Activity/Fragment, récupérer le token :
```kotlin
val token = intent.data?.getQueryParameter("token")
// Appeler GET /api/auth/reset-password?token=xxx pour vérifier,
// puis POST /api/auth/reset-password avec le nouveau mot de passe
```

---

## Extensions récentes à implémenter côté Android

### GET /api/clients/plan — Consultation du plan nutritionnel du client

Session requise (`clientId` en session HTTP). Retourne le plan le plus récent attribué par le nutritionniste (`findLatestByClientId`), avec pour chaque repas les macros par portion, la description/instructions du plat et la liste des aliments (`quantiteG` pour 1 portion ; multiplier par `nbPortions` à l'affichage).

- Réponse nominale : `{ id, titre, dateDebut, dateFin, kcalCible, proteinesCible, glucidesCible, lipidesCible, notes, dateCreation, objectif: { code, nomFr }, nutritionniste: { id, nom, prenom }, repas: [ { id, jour (1..7), typeRepas (PETIT_DEJEUNER|DEJEUNER|DINER|COLLATION), nbPortions, platId, platNom, platDescription, platInstructions, kcal, proteines, glucides, lipides, fibres, aliments: [ { alimentId, nom, quantiteG, kcal, proteines, glucides, lipides } ] } ] }`
- Sans plan : `{ "message": "Aucun plan nutritionnel pour ce client.", "plan": null }` → afficher un état vide.
- Codes : `401` non connecté, `404` client introuvable.

### POST /api/client/analyze-food — Analyse IA d'une photo de repas

Multipart `image` (JPEG/PNG/WEBP, ≤ 5 Mo), session client requise. Le backend valide puis relaie l'image au webhook n8n (`app.n8n.analyze-food-url`, champ binaire `image`) et renvoie sa réponse JSON telle quelle.

- Codes : `401` non connecté, `400` image absente/illisible, `413` trop volumineuse, `415` format non supporté, `502` webhook/IA indisponible.
- Réponse du workflow n8n :
```json
{
  "success": true,
  "is_food": true,
  "meal_name": "",
  "description": "",
  "estimated": true,
  "confidence": 0.0,
  "total_weight_g": 0,
  "total_nutrition": { "calories": 0, "protein_g": 0, "carbs_g": 0, "fat_g": 0, "fiber_g": 0, "sugar_g": 0, "saturated_fat_g": 0, "sodium_mg": 0, "cholesterol_mg": 0 },
  "foods": [ { "name": "", "estimated_weight_g": 0, "calories": 0, "protein_g": 0, "carbs_g": 0, "fat_g": 0, "fiber_g": 0, "sugar_g": 0, "saturated_fat_g": 0, "sodium_mg": 0, "cholesterol_mg": 0, "cooking_method": "" } ],
  "possible_allergens": [],
  "uncertainties": [],
  "error": null
}
```
- Si `is_food == false` ou `foods` vide → afficher « Aucun aliment détecté » et proposer une autre image.
- Côté Android : compresser la photo (côté max ~1600 px, JPEG) avant envoi pour rester sous 5 Mo.
