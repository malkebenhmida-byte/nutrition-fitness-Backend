# Prompt — Module Suivi Sportif & Statistiques (Android Kotlin)

## Contexte du projet

Application Android de suivi nutritionnel et sportif.
Backend : **Spring Boot 3.5.7 + MySQL**, authentification par **session HTTP** (cookie `JSESSIONID`).
Le client est déjà authentifié dans l'app (session active après login) — tous les endpoints ci-dessous exigent ce cookie.

**Base URL :** `http://10.0.2.2:8081` (émulateur) ou `http://<IP_LAN>:8081` (appareil physique).
**Important :** conserve le cookie de session entre requêtes (`CookieJar` OkHttp / cookie manager Retrofit), sinon chaque appel renverra `401`.

---

## Ce qui existe déjà côté backend

### Table `activite` (journal sportif de l'utilisateur)

Journal des activités **saisies par le client lui-même** — à ne pas confondre avec les séances sportives (`GET /api/clients/seances`), qui sont des programmes créés par le professionnel.

| Colonne | Type | Rôle |
|---|---|---|
| `client_id` | FK → client | Auteur de l'activité |
| `exercice_id` | FK → exercice (nullable) | Exercice de la bibliothèque si référencé |
| `nom` | VARCHAR(100) | Libellé (nom de l'exercice ou saisie libre) |
| `date_activite` | DATETIME | Date de réalisation |
| `duree_minutes` | INT (> 0) | Durée en minutes |
| `intensite` | FAIBLE / MODEREE / ELEVEE | Intensité déclarée |
| `calories` | DECIMAL(7,2) | Calories dépensées estimées |

Les calories sont calculées côté backend (formule ACSM, MET 3/5/8 selon l'intensité, poids du profil) et **recalculées à chaque modification** : l'app n'a jamais à les calculer.

---

## Endpoints à consommer (tous : session client requise)

### 1. Catalogue d'exercices — US19

```
GET /api/clients/exercices?search=squat&niveau=debutant
```

`search` et `niveau` sont optionnels et combinables. Réponse 200 :

```json
[
  {
    "id": 1,
    "nom": "Squat",
    "niveau": "debutant",
    "description": "Exercice de renforcement musculaire...",
    "musclesCibles": "Quadriceps, fessiers et ischio-jambiers",
    "series": 3,
    "repetitions": 12,
    "dureeEstimeeMinutes": 5,
    "intensite": "moderee",
    "photo": "squat.jpg",
    "kcalReference30min": 183.8
  }
]
```

- `photo` est un **nom de fichier** servi par le backend : `GET /exercices/{photo}` (images déjà utilisées par l'écran des séances).
- `kcalReference30min` : dépense de référence pour 30 minutes à 70 kg — à afficher sur la fiche exercice.

Codes d'erreur : `401` (non connecté).

### 2. Enregistrer une activité — US20

```
POST /api/clients/activites
Content-Type: application/json
```

Body (tous les champs date/nom/exerciceId sont optionnels ; durée et intensité obligatoires) :

```json
{
  "nom": "Course à pied",
  "exerciceId": null,
  "date": "2026-12-10",
  "dureeMinutes": 45,
  "intensite": "MODEREE"
}
```

Règles :
- `nom` **ou** `exerciceId` doit être fourni (si seul `exerciceId` est fourni, le backend copie le nom de l'exercice).
- `date` : format `AAAA-MM-JJ` ; si absente, c'est « maintenant » ; interdite dans le futur.
- `intensite` : `FAIBLE`, `MODEREE` ou `ELEVEE`.
- `dureeMinutes` : entier > 0.

Réponse 201 :

```json
{
  "id": 1,
  "nom": "Course à pied",
  "exerciceId": null,
  "photo": null,
  "date": "2026-12-10T00:00:00",
  "dureeMinutes": 45,
  "intensite": "MODEREE",
  "calories": 315.0
}
```

Codes d'erreur : `400` (durée ≤ 0, intensité invalide, date invalide/future, ni nom ni exercice), `401`, `404` (exercice introuvable).

### 3. Modifier une activité — US20

```
PUT /api/clients/activites/{id}
```

Même corps que la création, **tous champs optionnels** : un champ absent est conservé tel quel (nom, exercice, date). Les calories sont recalculées avec la nouvelle durée/intensité. Réponse 200 : l'activité mise à jour (même forme que la création). Codes : `400`, `401`, `404` (activité inexistante **ou appartenant à un autre client**).

### 4. Supprimer une activité — US20

```
DELETE /api/clients/activites/{id}
```

Réponse 200 : `{"message": "Activité supprimée avec succès."}`. Codes : `401`, `404`.

### 5. Historique sportif — US22

```
GET /api/clients/activites?debut=2026-12-01&fin=2026-12-14
```

`debut`/`fin` optionnels (`AAAA-MM-JJ`) ; sans filtre, tout l'historique. Tri : du plus récent au plus ancien. Réponse 200 :

```json
{
  "nombre": 2,
  "totalMinutes": 75,
  "totalCalories": 651.00,
  "activites": [
    { "id": 2, "nom": "Squat", "exerciceId": 17, "photo": "Burpees.jpg",
      "date": "2026-12-14T22:29:03", "dureeMinutes": 30,
      "intensite": "ELEVEE", "calories": 336.00 },
    { "id": 1, "nom": "Course à pied", "exerciceId": null, "photo": null,
      "date": "2026-12-10T00:00:00", "dureeMinutes": 45,
      "intensite": "MODEREE", "calories": 315.00 }
  ]
}
```

### 6. Saisir une mesure de poids — alimente la courbe

```
POST /api/clients/poids
```

Body : `{ "poids": 79.2, "date"?: "2026-12-14", "note"?: "matin" }` (`date` = aujourd'hui par défaut, jamais future ; plage 20–350 kg). Réponse 201 :

```json
{ "message": "Poids enregistré avec succès.", "poids": 79.2, "date": "2026-12-14T22:29:03" }
```

Le profil (`poids` courant) est mis à jour automatiquement côté backend.

### 7. Courbe de poids — US37

```
GET /api/clients/statistiques/poids?jours=30
```

Réponse 200 : `[{ "date": "2026-12-14T22:28:58", "poids": 80.00 }, ...]` — ordre chronologique, points à passer au graphique en courbe. `jours` : défaut 30, min 1, max 365.

### 8. Calories dépensées par jour — US37

```
GET /api/clients/statistiques/calories?jours=30
```

Réponse 200 : `[{ "date": "2026-12-10", "calories": 315.00 }, { "date": "2026-12-14", "calories": 336.00 }]` — points à passer au graphique en barres (une barre par jour actif). Ce sont les **dépenses sportives** ; les calories consommées suivront le journal alimentaire (US8, pas encore implémenté backend).

### 9. Statistiques complètes (tableau de bord) — US37

```
GET /api/clients/statistiques?jours=30
```

Réponse 200 (un seul appel pour tout l'écran) :

```json
{
  "periodeJours": 29,
  "objectif": "perdre_poids",
  "poidsActuel": 79.20,
  "poids": [{ "date": "...", "poids": 80.00 }, { "date": "...", "poids": 79.20 }],
  "caloriesDepenseesParJour": [{ "date": "2026-12-10", "calories": 315.00 }],
  "nombreActivites": 2,
  "minutesSportives": 75,
  "caloriesDepenseesTotal": 651.00,
  "nombreChangementsObjectif": 1
}
```

### 10. Historique des progrès — US38

```
GET /api/clients/historique?debut=2026-12-01&fin=2026-12-14
```

Réponse 200 : `{ "debut": "...", "fin": "...", "poids": [...], "objectifs": [...], "activites": [...] }` où :
- `poids` : `[{ "date", "poids", "note" }]` (note nullable) ;
- `objectifs` : `[{ "objectif": "perdre_poids", "dateChangement": "..." }]` ;
- `activites` : même forme que le journal US22 (sans les totaux).

Sans paramètres : tout l'historique depuis le début.

### 11. Comparer deux périodes — US38

```
GET /api/clients/progres/comparaison?p1debut=2026-11-01&p1fin=2026-11-30&p2debut=2026-12-01&p2fin=2026-12-14
```

Les quatre dates `AAAA-MM-JJ` sont **obligatoires**. Réponse 200 :

```json
{
  "periode1": { "debut": "...", "fin": "...", "nombreMesuresPoids": 0,
                "poidsDebut": null, "poidsFin": null, "variationPoids": null,
                "nombreActivites": 0, "minutesSportives": 0,
                "caloriesDepensees": 0, "nombreChangementsObjectif": 0,
                "dernierObjectif": null },
  "periode2": { "...": "mêmes champs, exemple : variationPoids = -0.80," }
}
```

Tous les champs numériques peuvent être `null`/0 si la période ne contient aucune donnée — gérer l'affichage « pas assez de données » dans ce cas.

---

## Écrans à implémenter

### A. Bibliothèque d'exercices (US19)

- Liste scrollable avec champ de recherche (nom) et filtre par niveau (`debutant` / `intermediaire` / `avance`) — appeler l'endpoint 1 à chaque frappe (debounce 300 ms).
- Fiche exercice : photo (via `GET /exercices/{photo}`), description, muscles ciblés, séries/répétitions, `kcalReference30min`.
- Bouton « Enregistrer comme activité » → ouvre l'écran B pré-rempli (`exerciceId`, nom).

### B. Journal / ajout d'activité (US20)

- Formulaire : activité (nom libre **ou** exercice choisi depuis A), date (sélecteur, défaut aujourd'hui), durée en minutes (minuteur ou saisie, > 0), intensité (segmented control FAIBLE/MODEREE/ELEVEE).
- À la création : appeler l'endpoint 2, afficher les calories renvoyées (« ~315 kcal ») et rafraîchir le journal.
- Journal : liste chronologique (du plus récent au plus ancien) avec badge d'intensité, durée, calories ; actions modifier / supprimer (endpoints 3 et 4) ; en-tête avec les totaux `totalMinutes` / `totalCalories` ; filtres par période (endpoint 5).

### C. Poids (saisie + courbe)

- Écran de saisie : champ poids + date + note optionnelle (endpoint 6).
- La courbe de poids vit dans l'écran statistiques (endpoint 7).

### D. Statistiques (US37)

- Un seul appel à l'endpoint 9 au chargement.
- Graphique **courbe** : `poids` (axe X = date, axe Y = kg, légende « Poids (kg) »).
- Graphique **barres** : `caloriesDepenseesParJour` (axe X = jour, axe Y = kcal, légende « Calories dépensées (kcal) »).
- Cartes de synthèse : objectif courant, poids actuel, nombre d'activités, minutes sportives, calories totales.
- Sélecteur de période 7 / 30 / 90 jours (recharge l'endpoint 9 avec `jours`).
- Bouton « Comparer deux périodes » → écran E.

### E. Progrès et comparaison (US38)

- Écran historique (endpoint 10) : trois sections triées par date — mesures de poids (avec note), changements d'objectif, activités — filtrables par période.
- Écran comparaison : quatre sélecteurs de dates (période 1 et période 2, la période 1 devant précéder la période 2 côté UX) puis appel à l'endpoint 11 ; afficher côte à côte poids début/fin/variation (flèche ↗/↘ selon le signe), nombre d'activités, minutes, calories dépensées ; message « pas assez de données » quand `poidsDebut` est `null`.

---

## Structure de données Kotlin recommandée

```kotlin
data class ExerciceDto(
    val id: Int,
    val nom: String,
    val niveau: String?,
    val description: String?,
    val musclesCibles: String?,
    val series: Int?,
    val repetitions: Int?,
    val dureeEstimeeMinutes: Int?,
    val intensite: String?,
    val photo: String?,
    val kcalReference30min: Double
)

data class ActiviteDto(
    val id: Int,
    val nom: String,
    val exerciceId: Int?,
    val photo: String?,
    val date: String,          // ISO-8601 LocalDateTime
    val dureeMinutes: Int,
    val intensite: String,     // FAIBLE / MODEREE / ELEVEE
    val calories: Double
)

data class ActivitesPageDto(
    val nombre: Int,
    val totalMinutes: Long,
    val totalCalories: Double,
    val activites: List<ActiviteDto>
)

data class EnregistrerActiviteRequest(
    val nom: String? = null,
    val exerciceId: Int? = null,
    val date: String? = null,       // AAAA-MM-JJ
    val dureeMinutes: Int,
    val intensite: String
)

data class EnregistrerPoidsRequest(
    val poids: Double,
    val date: String? = null,
    val note: String? = null
)

data class PointPoidsDto(val date: String, val poids: Double)
data class PointCaloriesDto(val date: String, val calories: Double)

data class StatistiquesDto(
    val periodeJours: Long,
    val objectif: String?,
    val poidsActuel: Double?,
    val poids: List<PointPoidsDto>,
    val caloriesDepenseesParJour: List<PointCaloriesDto>,
    val nombreActivites: Int,
    val minutesSportives: Long,
    val caloriesDepenseesTotal: Double,
    val nombreChangementsObjectif: Long
)

data class PeriodeResumeDto(
    val debut: String, val fin: String,
    val nombreMesuresPoids: Int,
    val poidsDebut: Double?, val poidsFin: Double?, val variationPoids: Double?,
    val nombreActivites: Int,
    val minutesSportives: Long,
    val caloriesDepensees: Double,
    val nombreChangementsObjectif: Int,
    val dernierObjectif: String?
)

data class ComparaisonDto(val periode1: PeriodeResumeDto, val periode2: PeriodeResumeDto)
```

## Extension du service Retrofit

```kotlin
interface SportApiService {

    @GET("api/clients/exercices")
    suspend fun listerExercices(
        @Query("search") search: String? = null,
        @Query("niveau") niveau: String? = null
    ): Response<List<ExerciceDto>>

    @POST("api/clients/activites")
    suspend fun creerActivite(
        @Body request: EnregistrerActiviteRequest
    ): Response<ActiviteDto>

    @PUT("api/clients/activites/{id}")
    suspend fun modifierActivite(
        @Path("id") id: Int,
        @Body request: EnregistrerActiviteRequest
    ): Response<ActiviteDto>

    @DELETE("api/clients/activites/{id}")
    suspend fun supprimerActivite(@Path("id") id: Int): Response<Unit>

    @GET("api/clients/activites")
    suspend fun mesActivites(
        @Query("debut") debut: String? = null,
        @Query("fin") fin: String? = null
    ): Response<ActivitesPageDto>

    @POST("api/clients/poids")
    suspend fun enregistrerPoids(
        @Body request: EnregistrerPoidsRequest
    ): Response<PoidsEnregistreDto>

    @GET("api/clients/statistiques")
    suspend fun mesStatistiques(@Query("jours") jours: Int? = null): Response<StatistiquesDto>

    @GET("api/clients/statistiques/poids")
    suspend fun courbePoids(@Query("jours") jours: Int? = null): Response<List<PointPoidsDto>>

    @GET("api/clients/statistiques/calories")
    suspend fun caloriesParJour(@Query("jours") jours: Int? = null): Response<List<PointCaloriesDto>>

    @GET("api/clients/historique")
    suspend fun historique(
        @Query("debut") debut: String? = null,
        @Query("fin") fin: String? = null
    ): Response<HistoriqueProgresDto>

    @GET("api/clients/progres/comparaison")
    suspend fun comparerPeriodes(
        @Query("p1debut") p1debut: String,
        @Query("p1fin") p1fin: String,
        @Query("p2debut") p2debut: String,
        @Query("p2fin") p2fin: String
    ): Response<ComparaisonDto>
}
```

---

## Gestion des erreurs (matrice UI)

| Situation | Code | Comportement attendu |
|---|---|---|
| Session expirée | `401` | Effacer l'état local, message « Votre session a expire, reconnectez-vous », redirection vers Connexion |
| Durée ≤ 0 / intensité invalide / date future / ni nom ni exercice | `400` | Afficher le champ `message` de la réponse sous le formulaire |
| Activité ou exercice introuvable | `404` | Message contextuel + rafraîchir la liste |
| Réseau / serveur injoignable | `IOException` / `5xx` | Message « Impossible de charger vos donnees » + bouton Réessayer (ne jamais laisser un écran blanc) |
| Période sans données (comparaison, courbes) | `200` avec listes vides ou `null` | État vide explicite (« Pas encore de donnees pour cette periode »), pas d'erreur |
| Chargement | — | `CircularProgressIndicator` pendant chaque appel ; shimmer sur les listes |

## Points importants

1. **Jamais de calcul de calories côté mobile** : le backend renvoie `calories` (création, modification, journal, statistiques) et `kcalReference30min` (catalogue). L'app se contente d'afficher.
2. **Dates** : `date` dans les bodies est `AAAA-MM-JJ` ; les dates renvoyées sont ISO-8601 (`2026-12-14T22:29:03`) — prévoir un `TypeAdapter` LocalDateTime ou parser en `String` et formater pour l'affichage.
3. **Séances ≠ activités** : conserver l'écran existant « Mes seances » (programme du professionnel) et ajouter un écran distinct « Mes activites » (journal personnel). Ne pas fusionner les deux sources.
4. **Polling inutile** ici : ce sont des données saisies par l'utilisateur lui-même ; un simple rafraîchissement (pull-to-refresh + retour de création/modification) suffit.
5. **Calories consommees / bilan net** : non disponibles tant que le journal alimentaire (US8) n'existe pas côté backend — ne pas afficher de carte « calories consommees », ou l'afficher en état « bientot disponible ».
6. **Accessibilite/UX graphiques** : légendes avec unités (kg, kcal), valeurs lisibles sur petit écran, gestion des périodes sans points.
