# README — Spécification du Diagramme de Classes
## Application : AppSuivieNutritionnelFitness
### Destinataire : Claude (IA) — Conception du diagramme UML de classes

---

## 1. CONTEXTE ET OBJECTIF

Ce document est une spécification complète destinée à la génération d'un **diagramme de classes UML** correct et exhaustif pour le projet **AppSuivieNutritionnelFitness**.

L'application est une plateforme de suivi nutritionnel et fitness composée de :
- Un **backend Spring Boot 3** (Java 21) avec persistance JPA/MySQL
- Un **frontend web React** (espace professionnel + admin)
- Une **application mobile Android** (Kotlin)

Le diagramme doit représenter **uniquement les entités réellement utilisées** dans le code, avec leurs attributs complets, leurs méthodes significatives, et toutes les relations inter-classes correctement typées (cardinalités, noms de rôle, sens de navigation).

---

## 2. CONVENTIONS UML À RESPECTER

| Élément | Convention |
|---|---|
| Visibilité | `+` public, `-` private, `#` protected |
| Types Java | `Integer`, `String`, `Boolean`, `BigDecimal`, `LocalDate`, `LocalDateTime` |
| Enums | Représentés comme des classes avec stéréotype `<<enumeration>>` |
| Clé primaire | Attribut `id : Integer` souligné (identifiant) |
| Relations | Flèche de composition `◆──`, agrégation `◇──`, association `──`, héritage `──▷` |
| Cardinalités | Notées aux deux extrémités de chaque relation |
| Classe d'association | `PlatAliment`, `PlanRepas`, `PlatImage`, `SuiviClient` sont des **classes d'association** |

---

## 3. INVENTAIRE DES ENTITÉS (classes à inclure)

### 3.1 Entités principales (acteurs du domaine)

---

#### `Client`
> Table : `client` — Utilisateur final de l'application mobile

**Attributs :**
```
- id                        : Integer          {PK, auto}
- nom                       : String           {NOT NULL, max 30}
- prenom                    : String           {NOT NULL, max 30}
- email                     : String           {NOT NULL, unique, max 50}
- numTel                    : String           {max 8}
- motDePasse                : String           {NOT NULL, max 255, bcrypt}
- dateNaissance             : LocalDate
- sexe                      : Sexe             {enum}
- poids                     : BigDecimal       {precision 5,2}
- taille                    : BigDecimal       {precision 3,2}
- objectif                  : Objectif         {enum, NOT NULL}
- dateCreation              : LocalDateTime    {NOT NULL}
- archive                   : Boolean          {NOT NULL, default false}
- dateSuppression           : LocalDateTime
- emailVerifie              : Boolean          {NOT NULL, default false}
- tokenVerification         : String           {max 255}
- tokenVerificationExpiration : LocalDateTime
- googleId                  : String           {unique, max 255}
- fcmToken                  : String           {max 512}
- resetToken                : String           {max 255}
- resetTokenExpiration      : LocalDateTime
- nouvelEmail               : String           {max 50}
```

**Méthodes :**
```
+ getAge() : int              // calcule l'âge depuis dateNaissance (Period.between)
+ getId() : Integer
+ getNom() : String
+ getPrenom() : String
+ getEmail() : String
+ getSexe() : Sexe
+ getObjectif() : Objectif
+ getPoids() : BigDecimal
+ getTaille() : BigDecimal
+ getEmailVerifie() : Boolean
+ getArchive() : Boolean
+ getFcmToken() : String
+ getGoogleId() : String
// + tous les setters correspondants
```

**Enum interne `Sexe` :** `HOMME`, `FEMME`

**Enum interne `Objectif` :** `perdre_poids`, `gagne_poids`, `maintenir_masse`, `ameliorer_condition`

> ⚠️ Note : `Client.Objectif` est un enum Java distinct de l'entité `Objectif` (table). Les deux coexistent.

---

#### `Professionnel`
> Table : `professionnel` — Nutritionniste ou coach suivi par l'admin

**Attributs :**
```
- id                    : Integer          {PK, auto}
- nom                   : String           {NOT NULL, max 50}
- prenom                : String           {NOT NULL, max 50}
- email                 : String           {NOT NULL, unique, max 100}
- motDePasse            : String           {NOT NULL, max 255, bcrypt}
- numTel                : String           {max 8}
- type                  : String           {NOT NULL, max 30}  // "nutritionniste" | "coach"
- sexe                  : String           {max 10}            // "HOMME" | "FEMME"
- numeroProfessionnel   : String           {max 255}           // nom du fichier CV PDF
- actif                 : Boolean          {NOT NULL, default false}
- dateCreation          : LocalDateTime    {NOT NULL}
- resetToken            : String           {max 255}
- resetTokenExpiration  : LocalDateTime
```

**Méthodes :**
```
+ getId() : Integer
+ getNom() : String
+ getPrenom() : String
+ getEmail() : String
+ getType() : String
+ getActif() : Boolean
// + tous les getters/setters
```

---

### 3.2 Entités de suivi et relation pro-client

---

#### `SuiviClient`  ← *classe d'association entre Professionnel et Client*
> Table : `suivi_client`

**Attributs :**
```
- id                : Integer       {PK, auto}
- professionnel     : Professionnel {FK, NOT NULL}
- client            : Client        {FK, NOT NULL}
- statut            : StatutSuivi   {enum, NOT NULL, default EN_ATTENTE}
- dateDebut         : LocalDateTime
- dateCreation      : LocalDateTime {NOT NULL, auto @PrePersist}
```

**Méthodes :**
```
+ getId() : Integer
+ getStatut() : StatutSuivi
+ getDateDebut() : LocalDateTime
// + getters/setters
```

---

#### `HistoriquePoids`
> Table : `historique_poids`

**Attributs :**
```
- id            : Integer       {PK, auto}
- client        : Client        {FK, NOT NULL}
- poids         : BigDecimal    {NOT NULL, precision 5,2}
- dateMesure    : LocalDateTime {NOT NULL}
- note          : String        {max 200}
```

**Méthodes :**
```
+ HistoriquePoids(client, poids, dateMesure)   // constructeur
+ getId() : Integer
+ getPoids() : BigDecimal
+ getDateMesure() : LocalDateTime
// + getters/setters
```

---

#### `HistoriqueObjectif`
> Table : `historique_objectif`

**Attributs :**
```
- id                : Integer           {PK, auto}
- client            : Client            {FK, NOT NULL}
- objectif          : Client.Objectif   {enum, NOT NULL}
- dateChangement    : LocalDateTime     {NOT NULL}
```

**Méthodes :**
```
+ HistoriqueObjectif(client, objectif, dateChangement)  // constructeur
+ getId() : Integer
+ getObjectif() : Client.Objectif
+ getDateChangement() : LocalDateTime
```

---

### 3.3 Messagerie

---

#### `Message`
> Table : `message`

**Attributs :**
```
- id            : Integer           {PK, auto}
- professionnel : Professionnel     {FK, NOT NULL}
- client        : Client            {FK, NOT NULL}
- expediteur    : Expediteur        {enum, NOT NULL, max 10}
- contenu       : String            {TEXT, NOT NULL}
- dateEnvoi     : LocalDateTime     {NOT NULL, auto @PrePersist}
- lu            : Boolean           {NOT NULL, default false}
```

**Méthodes :**
```
+ getId() : Integer
+ getExpediteur() : Expediteur
+ getContenu() : String
+ getLu() : Boolean
+ getDateEnvoi() : LocalDateTime
// + getters/setters
```

**Enum interne `Expediteur` :** `PRO`, `CLIENT`

---

### 3.4 Activités sportives

---

#### `Exercice`
> Table : `exercice` — Bibliothèque d'exercices prédéfinis

**Attributs :**
```
- id                    : Integer   {PK, auto}
- nom                   : String    {NOT NULL, max 100}
- niveau                : String    {max 30}   // "debutant" | "intermediaire" | "avance"
- description           : String    {max 500}
- musclesCibles         : String    {max 200}
- positionDepart        : String    {max 300}
- etapes                : String    {max 1000}
- series                : Integer
- repetitions           : Integer
- dureeSecondes         : Integer
- reposSecondes         : Integer
- dureeEstimeeMinutes   : Integer
- intensite             : String    {max 20}   // "faible" | "moderee" | "elevee"
- photo                 : String    {max 100}  // nom fichier dans /public/exercices/
```

**Méthodes :**
```
+ getId() : Integer
+ getNom() : String
+ getNiveau() : String
+ getPhoto() : String
// + tous les getters/setters
```

---

#### `Seance`
> Table : `seance` — Programme sportif créé par un professionnel pour un client

**Attributs :**
```
- id                : Integer           {PK, auto}
- nom               : String            {NOT NULL, max 100}
- description       : String            {max 500}
- dureeMinutes      : Integer
- dateCreation      : LocalDateTime     {NOT NULL}
- dateModification  : LocalDateTime
- client            : Client            {FK}
- professionnel     : Professionnel     {FK}
- exercices         : List<Exercice>    {ManyToMany → table seance_exercice}
```

**Méthodes :**
```
+ getId() : Integer
+ getNom() : String
+ getDureeMinutes() : Integer
+ getExercices() : List<Exercice>
// + getters/setters
```

---

#### `ActiviteSportive`
> Table : `activite` — Activité physique déclarée par le client lui-même

**Attributs :**
```
- id            : Integer       {PK, auto}
- client        : Client        {FK, NOT NULL}
- exercice      : Exercice      {FK, nullable}
- nom           : String        {NOT NULL, max 100}
- dateActivite  : LocalDateTime {NOT NULL}
- dureeMinutes  : Integer       {NOT NULL}
- intensite     : Intensite     {enum, NOT NULL}
- calories      : BigDecimal    {NOT NULL, precision 7,2}
- dateCreation  : LocalDateTime {NOT NULL, auto @PrePersist}
```

**Méthodes :**
```
+ getId() : Integer
+ getNom() : String
+ getDureeMinutes() : Integer
+ getCalories() : BigDecimal
// + getters/setters
```

**Enum interne `Intensite` :** `FAIBLE`, `MODEREE`, `ELEVEE`

---

### 3.5 Module nutritionnel

---

#### `Objectif`
> Table : `objectif` — Référentiel des objectifs nutritionnels (entité de référence)

**Attributs :**
```
- id        : Integer   {PK, auto}
- code      : String    {NOT NULL, unique, max 30}  // ex: "perdre_poids"
- nomFr     : String    {NOT NULL, max 80}
- nomAr     : String    {max 80}
```

**Méthodes :**
```
+ getId() : Integer
+ getCode() : String
+ getNomFr() : String
// + getters/setters
```

---

#### `CategorieAliment`
> Table : `categorie_aliment`

**Attributs :**
```
- id        : Integer   {PK, auto}
- nomFr     : String    {NOT NULL, unique, max 60}
- nomAr     : String    {max 60}
```

---

#### `Aliment`
> Table : `aliment` — Base de données nutritionnelle (valeurs pour 100g)

**Attributs :**
```
- id            : Integer           {PK, auto}
- nomFr         : String            {NOT NULL, max 120}
- nomAr         : String            {max 120}
- categorie     : CategorieAliment  {FK, NOT NULL}
- kcal100g      : BigDecimal        {NOT NULL}
- proteines100g : BigDecimal        {NOT NULL, default 0}
- glucides100g  : BigDecimal        {NOT NULL, default 0}
- lipides100g   : BigDecimal        {NOT NULL, default 0}
- fibres100g    : BigDecimal        {NOT NULL, default 0}
- source        : String            {max 100}
- imageUrl      : String            {max 500}
- actif         : boolean           {NOT NULL, default true}
```

**Méthodes :**
```
+ getId() : Integer
+ getNomFr() : String
+ getKcal100g() : BigDecimal
+ getProteines100g() : BigDecimal
// + getters/setters
```

---

#### `TagRegime`
> Table : `tag_regime` — Labels diététiques (sans gluten, végétarien, etc.)

**Attributs :**
```
- id        : Integer   {PK, auto}
- nomFr     : String    {NOT NULL, unique, max 60}
- nomAr     : String    {max 60}
```

---

#### `Media`
> Table : `media` — Fichiers images uploadés (pour les plats)

**Attributs :**
```
- id            : Integer       {PK, auto}
- url           : String        {NOT NULL, max 500}
- mimeType      : String        {NOT NULL, max 50}
- taille        : Long
- dateUpload    : LocalDateTime {NOT NULL, auto @PrePersist}
```

---

#### `Plat`
> Table : `plat` — Recette / plat avec macros calculées par portion

**Attributs :**
```
- id                : Integer           {PK, auto}
- nomFr             : String            {NOT NULL, max 150}
- nomAr             : String            {max 150}
- description       : String            {TEXT}
- instructions      : String            {TEXT}
- typeRepas         : TypeRepas         {enum, NOT NULL}
- createur          : Professionnel     {FK, nullable}  // null = catalogue global
- visibilite        : Visibilite        {enum, NOT NULL, default PRIVE}
- kcalPortion       : BigDecimal        {NOT NULL, default 0}
- proteinesPortion  : BigDecimal        {NOT NULL, default 0}
- glucidesPortion   : BigDecimal        {NOT NULL, default 0}
- lipidesPortion    : BigDecimal        {NOT NULL, default 0}
- fibresPortion     : BigDecimal        {NOT NULL, default 0}
- dateCreation      : LocalDateTime     {NOT NULL, auto @PrePersist}
- actif             : boolean           {NOT NULL, default true}
- ingredients       : List<PlatAliment> {OneToMany, cascade ALL}
- images            : List<PlatImage>   {OneToMany, cascade ALL}
- objectifs         : Set<Objectif>     {ManyToMany → table plat_objectif}
- tags              : Set<TagRegime>    {ManyToMany → table plat_tag}
```

**Méthodes :**
```
+ getId() : Integer
+ getNomFr() : String
+ getTypeRepas() : TypeRepas
+ getKcalPortion() : BigDecimal
+ getIngredients() : List<PlatAliment>
+ recalculerMacros() : void   // recalcule kcal/macros depuis les ingrédients
// + getters/setters
```

---

#### `PlatAliment`  ← *classe d'association entre Plat et Aliment*
> Table : `plat_aliment`

**Attributs :**
```
- id            : Integer       {PK, auto}
- plat          : Plat          {FK, NOT NULL}
- aliment       : Aliment       {FK, NOT NULL}
- quantiteG     : BigDecimal    {NOT NULL}  // quantité en grammes pour 1 portion
```

**Méthodes :**
```
+ PlatAliment(plat, aliment, quantiteG)   // constructeur
+ getId() : Integer
+ getQuantiteG() : BigDecimal
```

---

#### `PlatImage`  ← *classe d'association entre Plat et Media*
> Table : `plat_image` — Clé composite (platId + mediaId)

**Attributs :**
```
- id            : PlatImageId   {EmbeddedId composite}
- plat          : Plat          {FK}
- media         : Media         {FK}
- estPrincipale : boolean       {NOT NULL}
- ordre         : int           {NOT NULL}
```

---

#### `PlanNutritionnel`
> Table : `plan_nutritionnel` — Plan hebdomadaire créé par un nutritionniste pour un client

**Attributs :**
```
- id                : Integer       {PK, auto}
- nutritionniste    : Professionnel {FK, NOT NULL}
- client            : Client        {FK, NOT NULL}
- objectif          : Objectif      {FK, NOT NULL}  // entité Objectif (table)
- titre             : String        {max 150}
- dateDebut         : LocalDate     {NOT NULL}
- dateFin           : LocalDate
- kcalCible         : Integer
- proteinesCible    : BigDecimal
- glucidesCible     : BigDecimal
- lipidesCible      : BigDecimal
- notes             : String        {TEXT}
- dateCreation      : LocalDateTime {NOT NULL, auto @PrePersist}
- repas             : List<PlanRepas> {OneToMany, cascade ALL, orphanRemoval}
```

**Méthodes :**
```
+ getId() : Integer
+ getTitre() : String
+ getKcalCible() : Integer
+ getRepas() : List<PlanRepas>
+ getNutritionniste() : Professionnel
+ getClient() : Client
// + getters/setters
```

---

#### `PlanRepas`  ← *classe d'association entre PlanNutritionnel et Plat*
> Table : `plan_repas`

**Attributs :**
```
- id            : Integer           {PK, auto}
- plan          : PlanNutritionnel  {FK, NOT NULL}
- plat          : Plat              {FK, NOT NULL}
- jour          : Integer           {NOT NULL}   // 1=lundi ... 7=dimanche
- typeRepas     : TypeRepas         {enum, NOT NULL}
- nbPortions    : BigDecimal        {NOT NULL, default 1}
```

**Méthodes :**
```
+ getId() : Integer
+ getJour() : Integer
+ getTypeRepas() : TypeRepas
+ getNbPortions() : BigDecimal
```

---

### 3.6 Enums (classes stéréotypées `<<enumeration>>`)

| Enum | Valeurs |
|---|---|
| `Client.Sexe` | `HOMME`, `FEMME` |
| `Client.Objectif` | `perdre_poids`, `gagne_poids`, `maintenir_masse`, `ameliorer_condition` |
| `Message.Expediteur` | `PRO`, `CLIENT` |
| `ActiviteSportive.Intensite` | `FAIBLE`, `MODEREE`, `ELEVEE` |
| `StatutSuivi` | `EN_ATTENTE`, `ACTIF`, `TERMINE`, `REFUSE` |
| `TypeRepas` | `PETIT_DEJEUNER`, `DEJEUNER`, `DINER`, `COLLATION` |
| `Visibilite` | `PUBLIC`, `PRIVE` |

---

## 4. RELATIONS ENTRE CLASSES (exhaustif)

### 4.1 Relations impliquant `Client`

| Relation | Type | Cardinalité | Description |
|---|---|---|---|
| `Client` → `HistoriquePoids` | Composition `◆` | `1` ──  `0..*` | Un client a plusieurs mesures de poids |
| `Client` → `HistoriqueObjectif` | Composition `◆` | `1` ──  `0..*` | Un client a plusieurs changements d'objectif |
| `Client` → `SuiviClient` | Association | `1` ──  `0..*` | Un client peut être suivi par plusieurs pros |
| `Client` → `Message` | Association | `1` ──  `0..*` | Un client échange des messages |
| `Client` → `PlanNutritionnel` | Association | `1` ──  `0..*` | Un client peut avoir plusieurs plans |
| `Client` → `Seance` | Association | `1` ──  `0..*` | Un client peut avoir plusieurs séances |
| `Client` → `ActiviteSportive` | Composition `◆` | `1` ──  `0..*` | Un client enregistre ses activités |

### 4.2 Relations impliquant `Professionnel`

| Relation | Type | Cardinalité | Description |
|---|---|---|---|
| `Professionnel` → `SuiviClient` | Association | `1` ──  `0..*` | Un pro suit plusieurs clients |
| `Professionnel` → `Message` | Association | `1` ──  `0..*` | Un pro échange des messages |
| `Professionnel` → `PlanNutritionnel` | Association | `1` ──  `0..*` | Un nutritionniste crée des plans |
| `Professionnel` → `Seance` | Association | `1` ──  `0..*` | Un coach crée des séances |
| `Professionnel` → `Plat` | Association | `1` ──  `0..*` | Un pro peut créer des plats (createur) |

### 4.3 Relations du module nutritionnel

| Relation | Type | Cardinalité | Description |
|---|---|---|---|
| `Plat` → `PlatAliment` | Composition `◆` | `1` ──  `1..*` | Un plat a au moins un ingrédient |
| `PlatAliment` → `Aliment` | Association | `1` ──  `1` | Chaque ligne ingrédient référence un aliment |
| `Aliment` → `CategorieAliment` | Association | `1` ──  `1` | Chaque aliment appartient à une catégorie |
| `Plat` → `PlatImage` | Composition `◆` | `1` ──  `0..*` | Un plat peut avoir plusieurs images |
| `PlatImage` → `Media` | Association | `1` ──  `1` | Chaque image référence un média |
| `Plat` → `Objectif` | Association | `0..*` ──  `0..*` | Un plat convient à plusieurs objectifs (table plat_objectif) |
| `Plat` → `TagRegime` | Association | `0..*` ──  `0..*` | Un plat a plusieurs tags (table plat_tag) |
| `PlanNutritionnel` → `Objectif` | Association | `0..*` ──  `1` | Un plan cible un objectif |
| `PlanNutritionnel` → `PlanRepas` | Composition `◆` | `1` ──  `1..*` | Un plan contient au moins un repas |
| `PlanRepas` → `Plat` | Association | `1` ──  `1` | Chaque repas du plan référence un plat |

### 4.4 Relations du module sportif

| Relation | Type | Cardinalité | Description |
|---|---|---|---|
| `Seance` → `Exercice` | Association | `0..*` ──  `0..*` | Une séance contient plusieurs exercices (table seance_exercice) |
| `ActiviteSportive` → `Exercice` | Association | `0..*` ──  `0..1` | Une activité peut référencer un exercice (optionnel) |

---

## 5. ENTITÉS EXCLUES DU DIAGRAMME

Les entités suivantes existent dans le code source mais **ne sont pas utilisées** dans les fonctionnalités implémentées et actives :

| Entité | Raison d'exclusion |
|---|---|
| `PlatImageId` | Clé composite technique (EmbeddedId) — représentée dans PlatImage uniquement |
| `UniteMesure` | Entité créée mais non reliée à aucune autre entité dans le code actif |

---

## 6. RÉSUMÉ VISUEL — GROUPES THÉMATIQUES

Pour faciliter la lisibilité du diagramme, organiser les classes en **5 zones** :

```
┌─────────────────────────────────────────────────────────────────┐
│  ZONE 1 : ACTEURS                                               │
│  Client  ◄──────── SuiviClient ────────► Professionnel          │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  ZONE 2 : SUIVI CLIENT                                          │
│  HistoriquePoids    HistoriqueObjectif                          │
│       ▲                    ▲                                    │
│       └────────────────────┘                                    │
│                   Client                                        │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  ZONE 3 : MESSAGERIE                                            │
│  Client ◄──── Message ────► Professionnel                       │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  ZONE 4 : MODULE SPORTIF                                        │
│  Client ◄── Seance ──► Exercice                                 │
│  Client ◄── ActiviteSportive ──► Exercice                       │
│  Professionnel ──► Seance                                       │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  ZONE 5 : MODULE NUTRITIONNEL                                   │
│  CategorieAliment ◄── Aliment ◄── PlatAliment ──► Plat         │
│  Plat ──► PlatImage ──► Media                                   │
│  Plat ◄──► Objectif      Plat ◄──► TagRegime                   │
│  PlanNutritionnel ──► PlanRepas ──► Plat                        │
│  Professionnel ──► PlanNutritionnel ──► Client                  │
│  PlanNutritionnel ──► Objectif                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 7. NOTES IMPORTANTES POUR CLAUDE

1. **`Client.Objectif` ≠ entité `Objectif`** : `Client.Objectif` est un enum Java embarqué dans la classe `Client`. L'entité `Objectif` (table `objectif`) est une classe séparée utilisée dans `PlanNutritionnel`. Les deux doivent apparaître distinctement.

2. **`PlatAliment`, `PlanRepas`, `SuiviClient`** sont des **classes d'association** (elles portent des attributs sur la relation). Les représenter comme des classes reliées aux deux entités qu'elles associent.

3. **`PlatImage`** a une **clé composite** (`PlatImageId` = `platId` + `mediaId`). La représenter comme classe normale avec son EmbeddedId.

4. **`Seance` ↔ `Exercice`** : relation `ManyToMany` via table de jointure `seance_exercice` (sans attributs propres → flèche de navigation sans classe d'association).

5. **`Plat` ↔ `Objectif`** et **`Plat` ↔ `TagRegime`** : deux relations `ManyToMany` via tables `plat_objectif` et `plat_tag` (sans attributs propres).

6. **Enums** à représenter comme des types séparés avec stéréotype `<<enumeration>>` reliés par dépendance `- - ->` aux classes qui les utilisent.

7. Les **méthodes de cycle de vie JPA** (`@PrePersist`) comme `avantInsertion()` peuvent être omises du diagramme ou marquées avec stéréotype `<<lifecycle>>`.

8. Les **getters/setters** peuvent être omis ou groupés sous `// + getters/setters` pour garder le diagramme lisible. Inclure obligatoirement les **méthodes métier** : `Client.getAge()`, `Plat.recalculerMacros()`.

---

## 8. FICHIERS SOURCE DE RÉFÉRENCE

| Classe | Fichier source |
|---|---|
| `Client` | `src/main/java/.../Entity/Client.java` |
| `Professionnel` | `src/main/java/.../Entity/Professionnel.java` |
| `SuiviClient` | `src/main/java/.../Entity/SuiviClient.java` |
| `Message` | `src/main/java/.../Entity/Message.java` |
| `HistoriquePoids` | `src/main/java/.../Entity/HistoriquePoids.java` |
| `HistoriqueObjectif` | `src/main/java/.../Entity/HistoriqueObjectif.java` |
| `Seance` | `src/main/java/.../Entity/Seance.java` |
| `Exercice` | `src/main/java/.../Entity/Exercice.java` |
| `ActiviteSportive` | `src/main/java/.../Entity/ActiviteSportive.java` |
| `PlanNutritionnel` | `src/main/java/.../Entity/PlanNutritionnel.java` |
| `PlanRepas` | `src/main/java/.../Entity/PlanRepas.java` |
| `Plat` | `src/main/java/.../Entity/Plat.java` |
| `PlatAliment` | `src/main/java/.../Entity/PlatAliment.java` |
| `PlatImage` | `src/main/java/.../Entity/PlatImage.java` |
| `Aliment` | `src/main/java/.../Entity/Aliment.java` |
| `CategorieAliment` | `src/main/java/.../Entity/CategorieAliment.java` |
| `Objectif` | `src/main/java/.../Entity/Objectif.java` |
| `TagRegime` | `src/main/java/.../Entity/TagRegime.java` |
| `Media` | `src/main/java/.../Entity/Media.java` |
| `StatutSuivi` | `src/main/java/.../Entity/StatutSuivi.java` |
| `TypeRepas` | `src/main/java/.../Entity/TypeRepas.java` |
| `Visibilite` | `src/main/java/.../Entity/Visibilite.java` |

---

*Document généré le 15/12/2026 — AppSuivieNutritionnelFitness — Backend Spring Boot 3.5.7 / Java 21*
