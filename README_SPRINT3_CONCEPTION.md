# README — Conception Sprint 3
## Application : AppSuivieNutritionnelFitness
### Destinataire : Claude (IA) — Diagramme de Classes + Diagramme de Cas d'Utilisation

---

## ⚠️ INSTRUCTIONS PRÉLIMINAIRES POUR CLAUDE

Ce fichier contient **deux demandes de conception distinctes** pour le Sprint 3 uniquement :

1. **Un diagramme de classes UML** — entités, attributs, méthodes, relations
2. **Un diagramme de cas d'utilisation UML** — acteurs, cas d'utilisation, relations include/extend

Toutes les informations sont extraites directement du code source Java Spring Boot 3 (backend réel). Ne rien inventer. Ne pas inclure l'IA comme entité ou acteur (c'est une API externe transparente).

---

## PARTIE 1 — DIAGRAMME DE CLASSES SPRINT 3

---

### 1.1 — PÉRIMÈTRE DU SPRINT 3

Le Sprint 3 couvre les fonctionnalités suivantes :

| # | User Story |
|---|---|
| US-S3-1 | Consulter l'historique alimentaire (repas passés) |
| US-S3-2 | Télécharger une photo d'un aliment pour l'analyser |
| US-S3-3 | L'IA analyse automatiquement la photo (API externe — pas d'entité) |
| US-S3-4 | Identification de l'aliment à partir de la photo |
| US-S3-5 | Voir les informations nutritionnelles de l'aliment identifié |
| US-S3-6 | Consulter la liste des exercices avec leurs informations |
| US-S3-7 | Enregistrer la durée et l'intensité d'une activité sportive |
| US-S3-8 | Consulter l'historique sportif pour suivre sa progression |

---

### 1.2 — CONVENTIONS UML

| Élément | Convention |
|---|---|
| Visibilité | `+` public, `-` private |
| Types | `Integer`, `String`, `Boolean`, `BigDecimal`, `LocalDate`, `LocalDateTime`, `List<T>` |
| Clé primaire | attribut `id` souligné |
| Enum | stéréotype `<<enumeration>>` |
| Composition | `◆──` (cycle de vie dépendant) |
| Association | `──>` (référence) |
| Dépendance enum | `- - ->` (utilisation) |
| Cardinalités | aux deux extrémités de chaque relation |

---

### 1.3 — CLASSES DU DIAGRAMME

---

#### CLASSE : `Client`
> Entité centrale — l'utilisateur mobile qui effectue toutes les actions du Sprint 3

```
Client
─────────────────────────────────────────────────
- id              : Integer         {PK}
- nom             : String
- prenom          : String
- email           : String          {unique}
- poids           : BigDecimal      {kg, precision 5,2}
- taille          : BigDecimal      {m, precision 3,2}
- dateNaissance   : LocalDate
- sexe            : Sexe            {enum}
- objectif        : Objectif_enum   {enum Client.Objectif}
─────────────────────────────────────────────────
+ getAge() : int
+ getPoids() : BigDecimal
+ getObjectif() : Objectif_enum
```

> **Note :** Inclure uniquement les attributs pertinents pour ce sprint. Omettre les champs de sécurité (motDePasse, tokens, fcmToken, googleId) pour alléger le diagramme du sprint.

---

#### CLASSE : `Aliment`
> Base de données nutritionnelle — valeurs pour 100g

```
Aliment
─────────────────────────────────────────────────
- id              : Integer         {PK}
- nomFr           : String          {NOT NULL}
- nomAr           : String
- categorie       : CategorieAliment  {FK}
- kcal100g        : BigDecimal      {NOT NULL}
- proteines100g   : BigDecimal      {NOT NULL}
- glucides100g    : BigDecimal      {NOT NULL}
- lipides100g     : BigDecimal      {NOT NULL}
- fibres100g      : BigDecimal      {NOT NULL}
- source          : String
- imageUrl        : String
- actif           : boolean         {default true}
─────────────────────────────────────────────────
+ getId() : Integer
+ getNomFr() : String
+ getKcal100g() : BigDecimal
+ getProteines100g() : BigDecimal
+ getGlucides100g() : BigDecimal
+ getLipides100g() : BigDecimal
+ getFibres100g() : BigDecimal
+ isActif() : boolean
```

---

#### CLASSE : `CategorieAliment`
> Référentiel de catégories d'aliments (légumes, viandes, céréales, etc.)

```
CategorieAliment
─────────────────────────────────────────────────
- id      : Integer     {PK}
- nomFr   : String      {NOT NULL, unique}
- nomAr   : String
─────────────────────────────────────────────────
+ getId() : Integer
+ getNomFr() : String
```

---

#### CLASSE : `Exercice`
> Bibliothèque d'exercices sportifs prédéfinis (catalogue)

```
Exercice
─────────────────────────────────────────────────
- id                    : Integer   {PK}
- nom                   : String    {NOT NULL}
- niveau                : String    {"debutant"|"intermediaire"|"avance"}
- description           : String
- musclesCibles         : String
- positionDepart        : String
- etapes                : String
- series                : Integer
- repetitions           : Integer
- dureeSecondes         : Integer
- reposSecondes         : Integer
- dureeEstimeeMinutes   : Integer
- intensite             : String    {"faible"|"moderee"|"elevee"}
- photo                 : String    {nom fichier dans /public/exercices/}
─────────────────────────────────────────────────
+ getId() : Integer
+ getNom() : String
+ getNiveau() : String
+ getDureeEstimeeMinutes() : Integer
+ getIntensite() : String
+ getPhoto() : String
```

---

#### CLASSE : `ActiviteSportive`
> Activité physique déclarée par le client lui-même (US-S3-7, US-S3-8)
> ⚠️ À ne pas confondre avec `Seance` (programme créé par un professionnel)

```
ActiviteSportive
─────────────────────────────────────────────────
- id              : Integer             {PK}
- client          : Client              {FK, NOT NULL}
- exercice        : Exercice            {FK, nullable — optionnel}
- nom             : String              {NOT NULL, max 100}
- dateActivite    : LocalDateTime       {NOT NULL}
- dureeMinutes    : Integer             {NOT NULL, > 0}
- intensite       : Intensite           {enum, NOT NULL}
- calories        : BigDecimal          {NOT NULL, calculé auto, precision 7,2}
- dateCreation    : LocalDateTime       {NOT NULL, auto}
─────────────────────────────────────────────────
+ getId() : Integer
+ getNom() : String
+ getDureeMinutes() : Integer
+ getIntensite() : Intensite
+ getCalories() : BigDecimal
+ getDateActivite() : LocalDateTime
```

**Enum interne `Intensite` :** `FAIBLE`, `MODEREE`, `ELEVEE`

> **Règle métier importante :** Les calories sont calculées automatiquement par la formule ACSM :
> `kcal = MET × 3,5 × poids(kg) / 200 × durée(min)`
> Avec MET = 3.0 (FAIBLE), 5.0 (MODEREE), 8.0 (ELEVEE)

---

#### CLASSE : `HistoriquePoids`
> Courbe de poids du client — enregistrement de chaque mesure (US-S3-8)

```
HistoriquePoids
─────────────────────────────────────────────────
- id          : Integer       {PK}
- client      : Client        {FK, NOT NULL}
- poids       : BigDecimal    {NOT NULL, precision 5,2}
- dateMesure  : LocalDateTime {NOT NULL}
- note        : String        {max 200, optionnel}
─────────────────────────────────────────────────
+ HistoriquePoids(client, poids, dateMesure)   <<constructeur>>
+ getId() : Integer
+ getPoids() : BigDecimal
+ getDateMesure() : LocalDateTime
+ getNote() : String
```

---

#### CLASSE : `HistoriqueObjectif`
> Suivi des changements d'objectif du client dans le temps (US-S3-8)

```
HistoriqueObjectif
─────────────────────────────────────────────────
- id                : Integer           {PK}
- client            : Client            {FK, NOT NULL}
- objectif          : Objectif_enum     {enum Client.Objectif, NOT NULL}
- dateChangement    : LocalDateTime     {NOT NULL}
─────────────────────────────────────────────────
+ HistoriqueObjectif(client, objectif, dateChangement)   <<constructeur>>
+ getId() : Integer
+ getObjectif() : Objectif_enum
+ getDateChangement() : LocalDateTime
```

---

### 1.4 — ÉNUMÉRATIONS

```
<<enumeration>>
Intensite
─────────────
FAIBLE
MODEREE
ELEVEE
```

```
<<enumeration>>
Client.Objectif         (enum Java interne à Client)
─────────────
perdre_poids
gagne_poids
maintenir_masse
ameliorer_condition
```

```
<<enumeration>>
Client.Sexe             (enum Java interne à Client)
─────────────
HOMME
FEMME
```

---

### 1.5 — RELATIONS ENTRE CLASSES

#### Tableau complet des relations

| Classe source | Type | Classe cible | Cardinalité source | Cardinalité cible | Description |
|---|---|---|---|---|---|
| `Client` | Composition `◆` | `ActiviteSportive` | `1` | `0..*` | Un client enregistre ses activités sportives. Si le compte est supprimé, les activités le sont aussi. |
| `Client` | Composition `◆` | `HistoriquePoids` | `1` | `0..*` | Un client possède son historique de poids |
| `Client` | Composition `◆` | `HistoriqueObjectif` | `1` | `0..*` | Un client possède son historique d'objectifs |
| `ActiviteSportive` | Association `──>` | `Exercice` | `0..*` | `0..1` | Une activité peut (optionnellement) référencer un exercice de la bibliothèque. L'exercice existe indépendamment. |
| `Aliment` | Association `──>` | `CategorieAliment` | `0..*` | `1` | Chaque aliment appartient obligatoirement à une catégorie |

---

#### Détail des navigabilités

**`Client` → `ActiviteSportive` (Composition)**
- Direction : Client connaît ses activités
- Cascade : suppression du client → suppression des activités
- Annotation JPA : `@ManyToOne` côté `ActiviteSportive` (FK `client_id`)

**`ActiviteSportive` → `Exercice` (Association simple)**
- Direction : ActiviteSportive peut connaître son exercice (nullable)
- Pas de cascade : l'exercice est un élément du catalogue partagé
- Annotation JPA : `@ManyToOne(optional=true)` côté `ActiviteSportive` (FK `exercice_id`)

**`Aliment` → `CategorieAliment` (Association)**
- Direction : Aliment connaît sa catégorie
- Annotation JPA : `@ManyToOne(optional=false)` côté `Aliment` (FK `categorie_id`)

---

### 1.6 — CLASSES NON INCLUSES DANS CE SPRINT

Les classes suivantes existent dans le projet mais ne font pas partie du Sprint 3 :

| Classe exclue | Raison |
|---|---|
| `Professionnel` | Acteur pro — non impliqué dans les US du Sprint 3 |
| `SuiviClient` | Relation pro-client — hors périmètre Sprint 3 |
| `Message` | Messagerie — Sprint précédent |
| `PlanNutritionnel` | Créé par le pro — Sprint précédent |
| `PlanRepas` | Lié au plan nutritionnel |
| `Plat` | Catalogue nutritionnel pro |
| `PlatAliment` | Composition du plat |
| `PlatImage` | Image du plat |
| `Media` | Fichier média générique |
| `Objectif` (entité table) | Référentiel pro — utilisé dans PlanNutritionnel |
| `TagRegime` | Tags des plats |
| `Seance` | Programme créé par un professionnel |

---

### 1.7 — NOTE SUR L'ANALYSE D'IMAGE (US-S3-2 à US-S3-5)

L'analyse d'image via IA **n'introduit aucune nouvelle entité** dans le diagramme de classes car :

- La photo est transmise à un workflow **n8n externe** (Docker) via `POST /api/client/analyze-food`
- n8n appelle une API d'IA (OpenAI Vision / Gemini) et retourne du **texte JSON**
- Le résultat est retourné directement au mobile **sans persistance en base de données**
- Le frontend Android affiche les informations nutritionnelles reçues (kcal, macros, nom aliment)

Le flux est : `Mobile → Spring Boot → n8n (Docker) → IA → n8n → Spring Boot → Mobile`

**Dans le diagramme :** le contrôleur `FoodAnalysisController` peut être mentionné en note mais ne génère aucune classe métier.

---

### 1.8 — RÉSUMÉ VISUEL DU DIAGRAMME DE CLASSES SPRINT 3

```
                    CategorieAliment
                         ▲
                         │ 0..* ──► 1
                      Aliment
                   (catalogue nutritionnel)


    Client
    ───────
    id, nom, prenom, email
    poids, taille, dateNaissance
    sexe : Sexe
    objectif : Objectif
    + getAge()
      │
      │ 1 ◆──────────────── 0..* ActiviteSportive
      │                           id, nom
      │                           dateActivite
      │                           dureeMinutes
      │                           intensite : Intensite
      │                           calories
      │                                │
      │                                │ 0..* ──► 0..1  Exercice
      │                                            id, nom, niveau
      │                                            musclesCibles
      │                                            series, repetitions
      │                                            dureeEstimeeMinutes
      │                                            photo
      │
      │ 1 ◆──────────────── 0..* HistoriquePoids
      │                           id, poids, dateMesure, note
      │
      └─ 1 ◆──────────────── 0..* HistoriqueObjectif
                                   id, objectif, dateChangement
```

---

---

## PARTIE 2 — DIAGRAMME DE CAS D'UTILISATION SPRINT 3

---

### 2.1 — ACTEUR UNIQUE

Le Sprint 3 implique **un seul acteur** :

```
┌─────────────────────────────────┐
│          <<acteur>>             │
│           Utilisateur           │
│         (Client Mobile)         │
│                                 │
│ Personne inscrite sur l'app     │
│ Android, session active         │
└─────────────────────────────────┘
```

> Il n'y a pas d'acteur secondaire humain (admin, pro) dans ce sprint.
> L'API n8n/IA est un **système externe** — représentée comme `<<système externe>>` si nécessaire, mais pas comme acteur humain.

---

### 2.2 — FRONTIÈRE DU SYSTÈME

```
┌─────────────────────────────────────────────────────────────────┐
│              Système : AppSuivieNutritionnelFitness              │
│                      (Application Mobile Android)                │
│                                                                  │
│  ┌─────────────────────────────┐  ┌──────────────────────────┐  │
│  │    Module Alimentaire       │  │   Module Sportif         │  │
│  │  (Historique + Analyse IA)  │  │  (Exercices + Activités) │  │
│  └─────────────────────────────┘  └──────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

---

### 2.3 — CAS D'UTILISATION IDENTIFIÉS

#### MODULE 1 : Suivi Alimentaire

| ID | Cas d'utilisation | Description | US couverte |
|---|---|---|---|
| UC-01 | Consulter l'historique alimentaire | L'utilisateur accède à la liste de ses repas enregistrés | US-S3-1 |
| UC-02 | Télécharger une photo d'aliment | L'utilisateur sélectionne une image depuis la galerie ou prend une photo | US-S3-2 |
| UC-03 | Analyser l'image par IA | Le système envoie la photo au service d'analyse externe | US-S3-3 |
| UC-04 | Identifier l'aliment | Le système retourne le nom et les informations de l'aliment détecté | US-S3-4 |
| UC-05 | Consulter les informations nutritionnelles | L'utilisateur voit kcal, protéines, glucides, lipides de l'aliment identifié | US-S3-5 |

#### MODULE 2 : Suivi Sportif

| ID | Cas d'utilisation | Description | US couverte |
|---|---|---|---|
| UC-06 | Consulter la liste des exercices | L'utilisateur parcourt le catalogue d'exercices (filtrable par nom/niveau) | US-S3-6 |
| UC-07 | Voir le détail d'un exercice | L'utilisateur consulte description, muscles ciblés, séries, photo | US-S3-6 |
| UC-08 | Enregistrer une activité sportive | L'utilisateur saisit durée + intensité, les calories sont calculées auto | US-S3-7 |
| UC-09 | Modifier une activité sportive | L'utilisateur corrige une activité enregistrée | US-S3-7 |
| UC-10 | Supprimer une activité sportive | L'utilisateur supprime une activité de son journal | US-S3-7 |
| UC-11 | Consulter l'historique sportif | L'utilisateur voit son journal d'activités (filtrable par période) | US-S3-8 |
| UC-12 | Consulter les statistiques sportives | L'utilisateur voit courbe de poids + calories dépensées par jour | US-S3-8 |
| UC-13 | Enregistrer une mesure de poids | L'utilisateur saisit son poids du jour | US-S3-8 |
| UC-14 | Comparer deux périodes | L'utilisateur compare ses performances entre deux intervalles de dates | US-S3-8 |

---

### 2.4 — RELATIONS ENTRE CAS D'UTILISATION

#### Relations `<<include>>` (toujours exécuté, obligatoire)

| Cas principal | `<<include>>` | Cas inclus | Explication |
|---|---|---|---|
| UC-02 Télécharger photo | `<<include>>` | UC-03 Analyser par IA | Dès qu'une photo est envoyée, l'analyse est toujours déclenchée |
| UC-03 Analyser par IA | `<<include>>` | UC-04 Identifier l'aliment | L'identification est le résultat direct de l'analyse |
| UC-04 Identifier l'aliment | `<<include>>` | UC-05 Voir infos nutritionnelles | Les infos nutritionnelles sont toujours affichées après identification |
| UC-08 Enregistrer activité | `<<include>>` | Calculer les calories | Le calcul automatique des calories est systématique (formule ACSM) |

#### Relations `<<extend>>` (optionnel, conditionnel)

| Cas de base | `<<extend>>` | Cas d'extension | Condition |
|---|---|---|---|
| UC-06 Lister exercices | `<<extend>>` | UC-07 Voir le détail | Si l'utilisateur clique sur un exercice |
| UC-08 Enregistrer activité | `<<extend>>` | Associer à un exercice du catalogue | Si l'utilisateur choisit un exercice existant (optionnel) |
| UC-11 Historique sportif | `<<extend>>` | Filtrer par période | Si l'utilisateur applique un filtre date |
| UC-12 Statistiques | `<<extend>>` | UC-14 Comparer deux périodes | Si l'utilisateur active le mode comparaison |
| UC-13 Saisir poids | `<<extend>>` | Mise à jour poids profil | Le poids courant du profil est mis à jour automatiquement |

---

### 2.5 — DESCRIPTION TEXTUELLE DE CHAQUE CAS D'UTILISATION

---

#### UC-01 — Consulter l'historique alimentaire
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté (session active) |
| **Déclencheur** | Accès à l'onglet "Historique alimentaire" |
| **Scénario nominal** | 1. L'utilisateur ouvre l'historique alimentaire. 2. Le système retourne la liste des repas enregistrés triés par date. 3. L'utilisateur consulte ses repas passés. |
| **Postcondition** | La liste des repas est affichée |
| **Endpoint** | `GET /api/clients/plan` (plan nutritionnel assigné) |

---

#### UC-02 — Télécharger une photo d'aliment
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté |
| **Déclencheur** | L'utilisateur clique sur "Analyser un aliment" |
| **Scénario nominal** | 1. L'utilisateur choisit une image (galerie ou caméra). 2. L'image est validée (format JPEG/PNG/WEBP, taille < 10 Mo). 3. L'image est envoyée au système. `<<include UC-03>>` |
| **Scénario alternatif** | Si format invalide : message d'erreur "Format non supporté" |
| **Postcondition** | L'image est transmise pour analyse |
| **Endpoint** | `POST /api/client/analyze-food` |

---

#### UC-03 — Analyser l'image par IA
| Champ | Contenu |
|---|---|
| **Acteur** | Système (automatique) |
| **Précondition** | Image valide reçue |
| **Scénario nominal** | 1. Le système transmet l'image au service n8n (Docker port 8088). 2. n8n interroge l'API d'analyse visuelle. 3. Le résultat JSON est retourné. `<<include UC-04>>` |
| **Scénario d'exception** | Si n8n injoignable : erreur 502 "Service indisponible". Si timeout (> 120s) : erreur 504 "Réessayez avec une image plus petite". |
| **Postcondition** | Données nutritionnelles de l'aliment disponibles |

---

#### UC-05 — Consulter les informations nutritionnelles
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | UC-04 complété (aliment identifié) |
| **Scénario nominal** | 1. Le système affiche : nom de l'aliment, kcal, protéines, glucides, lipides (par 100g). 2. L'utilisateur consulte les valeurs. |
| **Postcondition** | Informations nutritionnelles affichées |

---

#### UC-06 — Consulter la liste des exercices
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté |
| **Déclencheur** | Accès à l'onglet "Exercices" |
| **Scénario nominal** | 1. Le système retourne le catalogue complet des exercices. 2. L'utilisateur peut filtrer par nom (`search`) ou niveau (`debutant/intermediaire/avance`). 3. Chaque exercice affiche : nom, niveau, muscles ciblés, durée estimée, photo, dépense calorique de référence (30 min / 70 kg). |
| **Extension** | `<<extend>> UC-07` si clic sur un exercice |
| **Endpoint** | `GET /api/clients/exercices?search=&niveau=` |

---

#### UC-07 — Voir le détail d'un exercice
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | UC-06 en cours — l'utilisateur a sélectionné un exercice |
| **Scénario nominal** | 1. Le système affiche le détail complet : description, position de départ, étapes, séries, répétitions, durée par série, temps de repos, photo. |
| **Postcondition** | Détail de l'exercice affiché |

---

#### UC-08 — Enregistrer une activité sportive
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté avec un poids renseigné |
| **Déclencheur** | L'utilisateur clique sur "Ajouter une activité" |
| **Scénario nominal** | 1. L'utilisateur saisit : nom (ou choisit un exercice du catalogue), date, durée (minutes), intensité (FAIBLE/MODEREE/ELEVEE). 2. `<<include>>` Calcul automatique des calories (formule ACSM). 3. L'activité est enregistrée et apparaît dans le journal. |
| **Scénario alternatif** | Si durée = 0 ou négative : message d'erreur. Si date dans le futur : rejetée. |
| **Postcondition** | Activité créée, calories calculées et stockées |
| **Endpoint** | `POST /api/clients/activites` |

---

#### UC-11 — Consulter l'historique sportif
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté |
| **Scénario nominal** | 1. Le système retourne la liste de toutes les activités enregistrées (du plus récent au plus ancien). 2. L'utilisateur voit : nom, date, durée, intensité, calories. 3. Totaux affichés : nombre d'activités, minutes totales, calories totales. |
| **Extension** | `<<extend>>` filtrage par période (debut/fin en AAAA-MM-JJ) |
| **Endpoint** | `GET /api/clients/activites?debut=&fin=` |

---

#### UC-12 — Consulter les statistiques sportives
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté avec historique existant |
| **Scénario nominal** | 1. Le système retourne : objectif actuel, poids actuel, courbe de poids (chronologique), barres de calories dépensées par jour, nombre d'activités, minutes sportives, calories totales, nombre de changements d'objectif. |
| **Paramètre** | `jours` (défaut : toute la période) |
| **Endpoints** | `GET /api/clients/statistiques` / `GET /api/clients/statistiques/poids` / `GET /api/clients/statistiques/calories` |

---

#### UC-13 — Enregistrer une mesure de poids
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté |
| **Scénario nominal** | 1. L'utilisateur saisit son poids (20–350 kg) et optionnellement une date et une note. 2. La mesure est sauvegardée. 3. Le poids courant du profil est mis à jour automatiquement. |
| **Postcondition** | Mesure enregistrée, profil client mis à jour |
| **Endpoint** | `POST /api/clients/poids` |

---

#### UC-14 — Comparer deux périodes
| Champ | Contenu |
|---|---|
| **Acteur** | Utilisateur (client mobile) |
| **Précondition** | Utilisateur connecté avec historique sur au moins deux périodes |
| **Scénario nominal** | 1. L'utilisateur saisit deux intervalles de dates (p1debut/p1fin, p2debut/p2fin). 2. Le système retourne pour chaque période : poids début/fin/variation, nombre d'activités, minutes sportives, calories dépensées, changements d'objectif, dernier objectif. |
| **Endpoint** | `GET /api/clients/progres/comparaison` |

---

### 2.6 — REPRÉSENTATION ASCII DU DIAGRAMME DE CAS D'UTILISATION

```
╔══════════════════════════════════════════════════════════════════════╗
║          Système : AppSuivieNutritionnelFitness — Sprint 3           ║
║                                                                      ║
║  ┌─────────────────────────────────────────────────────────────┐    ║
║  │               MODULE ALIMENTAIRE                            │    ║
║  │                                                             │    ║
║  │   (UC-01) Consulter historique alimentaire                  │    ║
║  │                                                             │    ║
║  │   (UC-02) Télécharger photo aliment                         │    ║
║  │               <<include>>                                   │    ║
║  │                   ↓                                         │    ║
║  │   (UC-03) Analyser image par IA ────────────────────────────╫──► [Service n8n]
║  │               <<include>>                                   │    ║
║  │                   ↓                                         │    ║
║  │   (UC-04) Identifier l'aliment                              │    ║
║  │               <<include>>                                   │    ║
║  │                   ↓                                         │    ║
║  │   (UC-05) Voir infos nutritionnelles                        │    ║
║  └─────────────────────────────────────────────────────────────┘    ║
║                                                                      ║
║  ┌─────────────────────────────────────────────────────────────┐    ║
║  │               MODULE SPORTIF                                │    ║
║  │                                                             │    ║
║  │   (UC-06) Consulter liste exercices                         │    ║
║  │               <<extend>> (si clic)                          │    ║
║  │                   ↓                                         │    ║
║  │   (UC-07) Voir détail exercice                              │    ║
║  │                                                             │    ║
║  │   (UC-08) Enregistrer activité sportive                     │    ║
║  │               <<include>> Calculer calories (ACSM)          │    ║
║  │               <<extend>> (exercice optionnel) ──► UC-06      │    ║
║  │                                                             │    ║
║  │   (UC-09) Modifier activité sportive                        │    ║
║  │   (UC-10) Supprimer activité sportive                       │    ║
║  │                                                             │    ║
║  │   (UC-11) Consulter historique sportif                      │    ║
║  │               <<extend>> (filtrage période)                 │    ║
║  │                                                             │    ║
║  │   (UC-12) Consulter statistiques sportives                  │    ║
║  │               <<extend>> ──► (UC-14) Comparer périodes      │    ║
║  │                                                             │    ║
║  │   (UC-13) Enregistrer mesure de poids                       │    ║
║  └─────────────────────────────────────────────────────────────┘    ║
╚══════════════════════════════════════════════════════════════════════╝
         ▲ Association (toutes les UC)
         │
  ┌──────────────┐
  │  Utilisateur │
  │ (Client mob) │
  └──────────────┘
```

---

### 2.7 — ENDPOINTS BACKEND ASSOCIÉS AUX UC

| UC | Méthode | Endpoint | Contrôleur |
|---|---|---|---|
| UC-01 | GET | `/api/clients/plan` | `ClientController` |
| UC-02 / UC-03 | POST | `/api/client/analyze-food` | `FoodAnalysisController` |
| UC-05 | — | Résultat JSON retourné par UC-03 | — |
| UC-06 | GET | `/api/clients/exercices?search=&niveau=` | `SportClientController` |
| UC-08 | POST | `/api/clients/activites` | `SportClientController` |
| UC-09 | PUT | `/api/clients/activites/{id}` | `SportClientController` |
| UC-10 | DELETE | `/api/clients/activites/{id}` | `SportClientController` |
| UC-11 | GET | `/api/clients/activites?debut=&fin=` | `SportClientController` |
| UC-12 | GET | `/api/clients/statistiques` | `SportClientController` |
| UC-12 (poids) | GET | `/api/clients/statistiques/poids?jours=` | `SportClientController` |
| UC-12 (calories) | GET | `/api/clients/statistiques/calories?jours=` | `SportClientController` |
| UC-13 | POST | `/api/clients/poids` | `SportClientController` |
| UC-14 | GET | `/api/clients/progres/comparaison` | `SportClientController` |
| UC-11 (historique) | GET | `/api/clients/historique?debut=&fin=` | `SportClientController` |

---

## RÉCAPITULATIF FINAL

### Diagramme de Classes Sprint 3
- **6 classes** : `Client`, `Aliment`, `CategorieAliment`, `Exercice`, `ActiviteSportive`, `HistoriquePoids`, `HistoriqueObjectif`
- **3 enums** : `Intensite`, `Client.Sexe`, `Client.Objectif`
- **5 relations** : 3 compositions (Client → activités/poids/objectifs), 2 associations (ActiviteSportive → Exercice, Aliment → CategorieAliment)

### Diagramme de Cas d'Utilisation Sprint 3
- **1 acteur** : Utilisateur (Client Mobile)
- **14 cas d'utilisation** répartis en 2 modules
- **4 relations include**, **5 relations extend**
- **1 système externe** : Service n8n/IA (non acteur)

---

*Document généré le 15/12/2026 — Sprint 3 — AppSuivieNutritionnelFitness*
*Backend : Spring Boot 3.5.7 / Java 21 — Controllers : FoodAnalysisController, SportClientController, NutritionController*
