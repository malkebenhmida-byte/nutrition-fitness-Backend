# Documentation Base de Données — AppSuivieNutritionnelFitness

## Contexte général

Application de suivi nutritionnel et fitness développée en **Spring Boot + MySQL**.
Elle implique trois types d'acteurs :

- **L'administrateur** : valide les comptes professionnels (pas de table dédiée, identifiants codés en dur)
- **Le professionnel** (nutritionniste ou coach) : suit ses clients, crée des plans alimentaires et des séances sportives, envoie des messages
- **Le client** : s'inscrit, reçoit un plan nutritionnel, effectue des séances sportives, consulte son évolution

La base de données compte **21 tables** organisées en **4 grandes familles**.

---

## Vue d'ensemble des familles de tables

```
┌─────────────────────────────────────────────────────────────────┐
│  FAMILLE 1 : Utilisateurs & Gestion des comptes                 │
│  client · professionnel · suivi_client · message                │
├─────────────────────────────────────────────────────────────────┤
│  FAMILLE 2 : Catalogue nutritionnel (données de référence)      │
│  categorie_aliment · aliment · unite_mesure · tag_regime        │
│  objectif · media                                               │
├─────────────────────────────────────────────────────────────────┤
│  FAMILLE 3 : Plats & Planification alimentaire                  │
│  plat · plat_aliment · plat_image · plat_objectif · plat_tag    │
│  plan_nutritionnel · plan_repas                                 │
├─────────────────────────────────────────────────────────────────┤
│  FAMILLE 4 : Suivi & Historique                                 │
│  historique_poids · historique_objectif                         │
└─────────────────────────────────────────────────────────────────┘
```

---

## FAMILLE 1 — Utilisateurs & Gestion des comptes

### Table `client`

**Rôle :** Stocke tous les clients inscrits dans l'application mobile.

**Pourquoi cette table ?**
Le client est l'utilisateur final de l'application mobile. Il s'inscrit, se connecte, consulte son plan alimentaire et ses séances sportives. Il peut aussi se connecter via Google. Ses données nutritionnelles (poids, taille, objectif) sont nécessaires pour que le nutritionniste crée un plan adapté.

**Colonnes principales :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant unique |
| `nom` | VARCHAR(30) | Nom de famille |
| `prenom` | VARCHAR(30) | Prénom |
| `email` | VARCHAR(50) UNIQUE | Adresse email (identifiant de connexion) |
| `num_tel` | VARCHAR(8) | Numéro de téléphone (8 chiffres) |
| `mot_de_passe` | VARCHAR(255) | Hash BCrypt du mot de passe |
| `date_naissance` | DATE | Date de naissance (remplace l'âge pour le calculer dynamiquement) |
| `sexe` | ENUM(HOMME, FEMME) | Sexe biologique (utilisé pour les calculs caloriques) |
| `poids` | DECIMAL(5,2) | Poids en kg |
| `taille` | DECIMAL(3,2) | Taille en mètres |
| `objectif` | ENUM | Objectif fitness : perdre_poids / gagne_poids / maintenir_masse / ameliorer_condition |
| `date_creation` | DATETIME | Date d'inscription |
| `archive` | BOOLEAN | Soft-delete : le client a supprimé son compte mais ses données restent visibles par le professionnel |
| `date_suppression` | DATETIME | Date de la suppression logique |
| `email_verifie` | BOOLEAN | true après vérification par email |
| `token_verification` | VARCHAR(255) | Token UUID pour vérifier l'email ou confirmer un changement d'email |
| `token_verification_expiration` | DATETIME | Expiration du token (24h) |
| `google_id` | VARCHAR(255) UNIQUE | Identifiant Google (sub) pour la connexion OAuth2 |
| `reset_token` | VARCHAR(255) | Token de réinitialisation du mot de passe (UUID) |
| `reset_token_expiration` | DATETIME | Expiration du reset token (15 minutes) |
| `nouvel_email` | VARCHAR(50) | Nouvel email en attente de confirmation |

**Note importante sur `archive` :**
Quand un client supprime son compte, il n'est **pas effacé** de la base. Il est archivé (`archive = true`, email anonymisé). Cela permet au nutritionniste et au coach de continuer à voir l'historique de leurs anciens clients.

---

### Table `professionnel`

**Rôle :** Stocke les nutritionnistes et les coachs sportifs qui utilisent l'interface web.

**Pourquoi cette table ?**
Le professionnel a un cycle de vie différent du client : il doit être **validé par l'administrateur** avant de pouvoir se connecter. Il soumet un CV PDF lors de son inscription. Une fois accepté, il peut gérer ses clients, créer des plans alimentaires (s'il est nutritionniste) ou des séances sportives (s'il est coach).

**Colonnes principales :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant unique |
| `nom` | VARCHAR(50) | Nom de famille |
| `prenom` | VARCHAR(50) | Prénom |
| `email` | VARCHAR(100) UNIQUE | Email de connexion |
| `mot_de_passe` | VARCHAR(255) | Hash BCrypt |
| `num_tel` | VARCHAR(8) | Numéro de téléphone |
| `type` | VARCHAR(30) | "nutritionniste" ou "coach" |
| `sexe` | VARCHAR(10) | Sexe du professionnel |
| `numero_professionnel` | VARCHAR(255) | Nom du fichier CV PDF stocké dans `uploads/cv/` |
| `actif` | BOOLEAN | false par défaut. Passe à true quand l'admin accepte le compte |
| `date_creation` | DATETIME | Date d'inscription |
| `reset_token` | VARCHAR(255) | Token de réinitialisation du mot de passe |
| `reset_token_expiration` | DATETIME | Expiration du token (15 minutes) |

**Rôle de l'administrateur vis-à-vis de cette table :**
L'administrateur n'a pas de table dédiée (ses identifiants sont codés en dur dans le code). Son rôle est de :
1. Lire le CV du professionnel (fichier PDF stocké dans `numero_professionnel`)
2. Changer `actif` de `false` à `true` pour autoriser la connexion
3. Supprimer le compte si le dossier est rejeté

**Résumé du flux admin ↔ professionnel :**
```
Professionnel s'inscrit       → actif = false
Admin consulte le CV          → lecture du fichier PDF
Admin accepte                 → actif = true  → le pro peut se connecter
Admin rejette                 → DELETE de la ligne → le pro est supprimé
```

---

### Table `suivi_client`

**Rôle :** Table de liaison entre un professionnel et un client. Représente la **relation de suivi** entre eux.

**Pourquoi cette table ?**
Un client peut être suivi par un nutritionniste ET un coach en même temps. Un professionnel peut avoir plusieurs clients. Cette table permet de modéliser cette relation many-to-many tout en ajoutant un statut (est-ce que le suivi est actif, terminé, refusé ?). Un professionnel ne voit dans sa liste que les clients dont le suivi est **ACTIF**.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `professionnel_id` | INT FK → professionnel | Le professionnel qui assure le suivi |
| `client_id` | INT FK → client | Le client suivi |
| `statut` | ENUM | EN_ATTENTE / ACTIF / TERMINE / REFUSE |
| `date_debut` | DATETIME | Début effectif du suivi |
| `date_creation` | DATETIME | Date de création de la relation |

**Relations :**
- `professionnel_id` → `professionnel.id` (ManyToOne)
- `client_id` → `client.id` (ManyToOne)

---

### Table `message`

**Rôle :** Stocke tous les messages échangés entre un professionnel et un client, dans une boîte de messagerie intégrée.

**Pourquoi cette table ?**
Le nutritionniste et le coach ont besoin de communiquer avec leurs clients pour donner des recommandations, répondre à des questions ou suivre leurs progrès. L'historique est conservé indéfiniment. Une conversation est identifiée par le couple `(professionnel_id, client_id)`.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant du message |
| `professionnel_id` | INT FK → professionnel | Le professionnel dans la conversation |
| `client_id` | INT FK → client | Le client dans la conversation |
| `expediteur` | ENUM(PRO, CLIENT) | Qui a envoyé ce message |
| `contenu` | TEXT | Contenu du message (max 2000 caractères) |
| `date_envoi` | DATETIME | Horodatage automatique |
| `lu` | BOOLEAN | false = non lu par le destinataire |

**Index :** `(professionnel_id, client_id)` pour accélérer la récupération d'une conversation. `date_envoi` pour le tri chronologique.

**Relations :**
- `professionnel_id` → `professionnel.id` (ManyToOne)
- `client_id` → `client.id` (ManyToOne)

---

## FAMILLE 2 — Catalogue nutritionnel (données de référence)

Ces tables forment le **catalogue d'aliments** et les données de référence utilisées pour construire les plats et les plans alimentaires. Elles sont alimentées par l'administrateur ou importées depuis une source nutritionnelle.

---

### Table `categorie_aliment`

**Rôle :** Regroupe les aliments par famille (Viandes, Légumes, Fruits, Laitages, Céréales, etc.).

**Pourquoi cette table ?**
Permet de filtrer et d'organiser la bibliothèque d'aliments. Sans catégorie, un nutritionniste devrait parcourir des centaines d'aliments sans organisation.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `nom_fr` | VARCHAR(60) UNIQUE | Nom en français (ex: "Viandes et Poissons") |
| `nom_ar` | VARCHAR(60) | Nom en arabe (bilingue) |

---

### Table `aliment`

**Rôle :** Référentiel de tous les aliments avec leurs valeurs nutritionnelles **pour 100 grammes**.

**Pourquoi cette table ?**
C'est la base de tout le système nutritionnel. Chaque aliment contient ses macros (calories, protéines, glucides, lipides, fibres) pour 100g. Quand un plat est créé, on indique la quantité de chaque aliment, et le système calcule automatiquement les macros du plat.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `nom_fr` | VARCHAR(120) | Nom en français |
| `nom_ar` | VARCHAR(120) | Nom en arabe |
| `categorie_id` | INT FK → categorie_aliment | Famille de l'aliment |
| `kcal_100g` | DECIMAL | Calories pour 100g |
| `proteines_100g` | DECIMAL | Protéines en g pour 100g |
| `glucides_100g` | DECIMAL | Glucides en g pour 100g |
| `lipides_100g` | DECIMAL | Lipides en g pour 100g |
| `fibres_100g` | DECIMAL | Fibres en g pour 100g |
| `source` | VARCHAR(100) | Source des données nutritionnelles |
| `image_url` | VARCHAR(500) | URL de l'image de l'aliment |
| `actif` | BOOLEAN | true = visible dans le catalogue |

**Relation :**
- `categorie_id` → `categorie_aliment.id` (ManyToOne)

---

### Table `unite_mesure`

**Rôle :** Définit des unités de mesure locales pour chaque aliment, au-delà du gramme.

**Pourquoi cette table ?**
En pratique, les gens ne pensent pas en grammes. Cette table permet de dire "1 baguette = 250g", "1 louche = 150g", "1 cuillère à soupe = 15g". Le nutritionniste peut ainsi raisonner en unités familières pour ses clients.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `aliment_id` | INT FK → aliment | L'aliment concerné |
| `libelle` | VARCHAR(60) | Nom de l'unité (ex: "1 baguette", "1 louche") |
| `equivalent_g` | DECIMAL | Équivalent en grammes |

**Relation :**
- `aliment_id` → `aliment.id` (ManyToOne)

---

### Table `objectif`

**Rôle :** Table de référence des objectifs nutritionnels (entité distincte de l'enum `Client.Objectif`).

**Pourquoi cette table ?**
L'enum `Client.Objectif` stocke le code de l'objectif dans le profil du client. Cette table entité stocke le même code avec son libellé complet (français + arabe) et permet de lier un plan nutritionnel à un objectif concret. Elle sert aussi à filtrer les plats recommandés selon l'objectif du client.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `code` | VARCHAR(30) UNIQUE | Code machine (ex: "perdre_poids") |
| `nom_fr` | VARCHAR(80) | Libellé français (ex: "Perdre du poids") |
| `nom_ar` | VARCHAR(80) | Libellé arabe |

---

### Table `tag_regime`

**Rôle :** Tags alimentaires pour classer les plats selon des régimes ou contraintes alimentaires.

**Pourquoi cette table ?**
Permet d'étiqueter les plats avec des caractéristiques comme "Sans gluten", "Végétarien", "Halal", "Faible en sel", etc. Le nutritionniste peut ainsi filtrer les plats adaptés aux contraintes de ses clients.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `nom_fr` | VARCHAR(60) UNIQUE | Tag en français |
| `nom_ar` | VARCHAR(60) | Tag en arabe |

---

### Table `media`

**Rôle :** Référentiel de tous les fichiers uploadés (images des plats).

**Pourquoi cette table ?**
Au lieu de stocker l'URL d'image directement dans la table `plat`, on centralise tous les médias dans une table dédiée. Cela permet de savoir quel média est utilisé où, de gérer les types MIME, les tailles de fichiers, et les dates d'upload.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `url` | VARCHAR(500) | Chemin ou URL d'accès au fichier |
| `mime_type` | VARCHAR(50) | Type MIME (ex: "image/jpeg") |
| `taille` | BIGINT | Taille en octets |
| `date_upload` | DATETIME | Date d'upload (automatique) |

---

## FAMILLE 3 — Plats & Planification alimentaire

C'est le cœur du module nutritionnel. Elle décrit comment les aliments sont combinés pour former des plats, et comment les plats sont organisés dans un plan hebdomadaire.

---

### Table `plat`

**Rôle :** Représente un plat cuisiné (une portion). C'est l'unité de base du plan alimentaire.

**Pourquoi cette table ?**
Un plat est une combinaison d'aliments avec des quantités précises. Il est classé par type de repas (petit-déjeuner, déjeuner, dîner). Ses macros nutritionnelles sont **pré-calculées et mises en cache** (colonnes `*_portion`), ce qui évite de recalculer à chaque consultation. Un plat peut être créé par un nutritionniste (privé) ou être dans le catalogue global de l'application (public).

**Colonnes principales :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `nom_fr` | VARCHAR(150) | Nom du plat en français |
| `nom_ar` | VARCHAR(150) | Nom en arabe |
| `description` | TEXT | Description générale du plat |
| `instructions` | TEXT | Instructions de préparation |
| `type_repas` | ENUM | PETIT_DEJEUNER / DEJEUNER / DINER / COLLATION |
| `createur_id` | INT FK → professionnel (nullable) | null = plat global du catalogue. Non null = plat créé par ce nutritionniste |
| `visibilite` | ENUM(PUBLIC, PRIVE) | PUBLIC = visible par tous, PRIVE = visible uniquement par son créateur |
| `kcal_portion` | DECIMAL | Calories calculées pour 1 portion (mis en cache) |
| `proteines_portion` | DECIMAL | Protéines en g (mis en cache) |
| `glucides_portion` | DECIMAL | Glucides en g (mis en cache) |
| `lipides_portion` | DECIMAL | Lipides en g (mis en cache) |
| `fibres_portion` | DECIMAL | Fibres en g (mis en cache) |
| `date_creation` | DATETIME | Date de création |
| `actif` | BOOLEAN | Plat disponible ou archivé |

**Pourquoi les colonnes `*_portion` ?**
Ces colonnes sont calculées automatiquement par la méthode `recalculerMacros()` qui parcourt tous les ingrédients et fait : `(quantiteG / 100) × valeur_100g`. Le résultat est stocké pour éviter de recalculer à chaque appel API.

**Relations :**
- `createur_id` → `professionnel.id` (ManyToOne, nullable)
- Liens vers `plat_aliment`, `plat_image`, `plat_objectif`, `plat_tag`

---

### Table `plat_aliment`

**Rôle :** Table de liaison entre un plat et ses ingrédients, avec la quantité en grammes.

**Pourquoi cette table ?**
Un plat est composé de plusieurs aliments en quantités précises. Cette table de liaison many-to-many enrichie permet d'indiquer "ce plat contient 150g de poulet et 100g de riz". Sans cette table, on ne pourrait pas calculer les macros.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `plat_id` | INT FK → plat | Le plat concerné |
| `aliment_id` | INT FK → aliment | L'aliment ingrédient |
| `quantite_g` | DECIMAL | Quantité en grammes pour 1 portion du plat |

**Exemple :** "Salade niçoise" contient : thon (100g), laitue (80g), tomates (120g), olives (30g).

---

### Table `plat_image` (clé composite)

**Rôle :** Associe des images (médias) à un plat, avec un ordre d'affichage et une image principale.

**Pourquoi cette table ?**
Un plat peut avoir plusieurs photos (angle différent, étapes de préparation). On doit savoir quelle image est la principale et dans quel ordre les afficher. La clé primaire est composite `(plat_id, media_id)`.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `plat_id` | INT FK → plat (PK partie 1) | Le plat |
| `media_id` | INT FK → media (PK partie 2) | Le fichier image |
| `est_principale` | BOOLEAN | true = image principale affichée en premier |
| `ordre` | INT | Ordre d'affichage dans la galerie |

---

### Table `plat_objectif` (table de jointure many-to-many)

**Rôle :** Relie un plat aux objectifs nutritionnels pour lesquels il est adapté.

**Pourquoi cette table ?**
Un plat "Blanc de poulet grillé" convient aussi bien pour "perdre du poids" (riche en protéines, faible en graisses) que pour "prendre de la masse". Cette table permet de filtrer les plats recommandés selon l'objectif du client.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `plat_id` | INT FK → plat | Le plat |
| `objectif_id` | INT FK → objectif | L'objectif nutritionnel |

---

### Table `plat_tag` (table de jointure many-to-many)

**Rôle :** Relie un plat à ses tags de régime alimentaire.

**Pourquoi cette table ?**
Un plat peut avoir plusieurs tags ("Végétarien", "Sans gluten", "Faible en calories"). Un tag peut s'appliquer à plusieurs plats.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `plat_id` | INT FK → plat | Le plat |
| `tag_id` | INT FK → tag_regime | Le tag de régime |

---

### Table `plan_nutritionnel`

**Rôle :** Plan alimentaire hebdomadaire créé par un nutritionniste pour un client spécifique.

**Pourquoi cette table ?**
C'est la table centrale du travail du nutritionniste. Elle regroupe tous les repas planifiés sur une semaine (du lundi au dimanche) pour un client. Elle contient aussi les objectifs caloriques cibles et les macros cibles pour guider la planification.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant du plan |
| `nutritionniste_id` | INT FK → professionnel | Le nutritionniste qui a créé le plan |
| `client_id` | INT FK → client | Le client bénéficiaire |
| `objectif_id` | INT FK → objectif | L'objectif nutritionnel du plan |
| `titre` | VARCHAR(150) | Nom du plan (ex: "Plan semaine 1 - Perte de poids") |
| `date_debut` | DATE | Début de la semaine du plan |
| `date_fin` | DATE | Fin de la semaine du plan |
| `kcal_cible` | INT | Calories journalières cibles |
| `proteines_cible` | DECIMAL | Objectif protéines en g/jour |
| `glucides_cible` | DECIMAL | Objectif glucides en g/jour |
| `lipides_cible` | DECIMAL | Objectif lipides en g/jour |
| `notes` | TEXT | Notes libres du nutritionniste |
| `date_creation` | DATETIME | Date de création du plan |

**Relations :**
- `nutritionniste_id` → `professionnel.id` (ManyToOne)
- `client_id` → `client.id` (ManyToOne)
- `objectif_id` → `objectif.id` (ManyToOne)
- Lien vers `plan_repas` (OneToMany)

---

### Table `plan_repas`

**Rôle :** Chaque ligne représente un créneau repas dans le plan hebdomadaire (jour × type de repas × plat assigné).

**Pourquoi cette table ?**
Le plan hebdomadaire a 21 créneaux potentiels (7 jours × 3 repas). Cette table stocke chaque créneau avec le plat assigné. Si lundi petit-déjeuner = "Crêpes aux fruits", cela donne une ligne : `plan_id=X, plat_id=Y, jour=1, type_repas=PETIT_DEJEUNER`.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `plan_id` | INT FK → plan_nutritionnel | Le plan auquel appartient ce repas |
| `plat_id` | INT FK → plat | Le plat assigné à ce créneau |
| `jour` | INT | 1=Lundi, 2=Mardi, ..., 7=Dimanche |
| `type_repas` | ENUM | PETIT_DEJEUNER / DEJEUNER / DINER / COLLATION |
| `nb_portions` | DECIMAL | Nombre de portions du plat (défaut : 1) |

**Relations :**
- `plan_id` → `plan_nutritionnel.id` (ManyToOne)
- `plat_id` → `plat.id` (ManyToOne)

---

## FAMILLE 4 — Suivi & Historique

Ces tables enregistrent automatiquement l'évolution du client dans le temps, permettant au professionnel de visualiser des graphiques et des statistiques.

---

### Table `historique_poids`

**Rôle :** Enregistre chaque mesure de poids d'un client avec sa date, pour tracer la courbe d'évolution.

**Pourquoi cette table ?**
La table `client` stocke uniquement le poids actuel. Cette table garde l'historique complet pour que le professionnel puisse voir si le client progresse vers son objectif (courbe de poids). Une nouvelle ligne est créée automatiquement à chaque modification du profil si le poids a changé, et lors de l'inscription initiale.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `client_id` | INT FK → client | Le client concerné |
| `poids` | DECIMAL(5,2) | Poids en kg |
| `date_mesure` | DATETIME | Date et heure de la mesure |
| `note` | VARCHAR(200) | Note optionnelle ("après sport", "matin à jeun"...) |

**Relation :**
- `client_id` → `client.id` (ManyToOne)

---

### Table `historique_objectif`

**Rôle :** Enregistre chaque changement d'objectif d'un client avec sa date.

**Pourquoi cette table ?**
Un client peut changer d'objectif au fil du temps (il a perdu du poids et veut maintenant maintenir). Cette table garde la trace de tous ces changements pour que le professionnel comprenne les décisions passées et adapte le suivi en conséquence.

**Colonnes :**

| Colonne | Type | Description |
|---|---|---|
| `id` | INT PK | Identifiant |
| `client_id` | INT FK → client | Le client concerné |
| `objectif` | ENUM(Client.Objectif) | Le nouvel objectif choisi |
| `date_changement` | DATETIME | Date et heure du changement |

**Relation :**
- `client_id` → `client.id` (ManyToOne)

---

## Schéma des relations — Vue complète

### Relations de la table `professionnel`

```
                        ┌─────────────────┐
            ┌───────────│  professionnel  │───────────────────┐
            │           └────────┬────────┘                   │
            │ crée               │ suit                        │ crée
            ▼                    ▼                             ▼
     ┌─────────┐        ┌────────────────┐             ┌─────────┐
     │  plat   │        │ suivi_client   │             │ message │
     └─────────┘        └───────┬────────┘             └────┬────┘
                                │                           │
                           suit │                           │ avec
                                ▼                           ▼
                          ┌──────────┐               ┌──────────┐
                          │  client  │───────────────▶│  client  │
                          └──────────┘               └──────────┘
```

### Relations du plan nutritionnel

```
 professionnel ──────crée──────▶ plan_nutritionnel ◀──── client
                                        │
                                        │ contient
                                        ▼
                                   plan_repas
                                        │
                                        │ assigne
                                        ▼
                                      plat
                                        │
                               ┌───────┴────────┐
                               ▼                ▼
                          plat_aliment      plat_image
                               │                │
                               ▼                ▼
                            aliment           media
                               │
                               ▼
                        categorie_aliment
```

### Relations du catalogue nutritionnel

```
 categorie_aliment ◀────── aliment ◀────── unite_mesure
                               │
                               │ ingrédient de
                               ▼
                           plat_aliment ──▶ plat ──▶ plat_objectif ──▶ objectif
                                             │
                                             └──────▶ plat_tag ──────▶ tag_regime
```

### Relations du suivi des historiques

```
 client ──▶ historique_poids
 client ──▶ historique_objectif
```

---

## Résumé de toutes les tables

| Table | Famille | Lignes typiques | Rôle résumé |
|---|---|---|---|
| `client` | Utilisateurs | ~1000 | Comptes clients de l'app mobile |
| `professionnel` | Utilisateurs | ~50 | Nutritionnistes et coachs |
| `suivi_client` | Utilisateurs | ~500 | Liens pro↔client |
| `message` | Utilisateurs | ~10000 | Historique des conversations |
| `categorie_aliment` | Catalogue | ~20 | Familles d'aliments |
| `aliment` | Catalogue | ~500 | Aliments avec macros/100g |
| `unite_mesure` | Catalogue | ~200 | Unités locales (louche, etc.) |
| `objectif` | Catalogue | 4 | Objectifs nutritionnels |
| `tag_regime` | Catalogue | ~15 | Tags diététiques |
| `media` | Catalogue | ~500 | Fichiers images |
| `plat` | Plats | ~200 | Plats cuisinés |
| `plat_aliment` | Plats | ~1000 | Ingrédients des plats |
| `plat_image` | Plats | ~400 | Images des plats |
| `plat_objectif` | Plats | ~500 | Plats ↔ objectifs |
| `plat_tag` | Plats | ~300 | Plats ↔ tags régime |
| `plan_nutritionnel` | Planning | ~1000 | Plans hebdomadaires |
| `plan_repas` | Planning | ~21000 | Créneaux repas des plans |
| `historique_poids` | Historique | ~50000 | Courbe de poids |
| `historique_objectif` | Historique | ~3000 | Changements d'objectif |

---

## Notes pour la création des diagrammes

### Diagramme 1 — Entité-Relation (ERD) global
Représenter toutes les tables avec leurs colonnes PK/FK et les cardinalités (1-N, N-N).
Tables clés à faire ressortir : `client`, `professionnel`, `plan_nutritionnel`, `plat`.

### Diagramme 2 — Flux administrateur
Montrer le cycle de vie d'un compte professionnel :
`inscription → actif=false → admin consulte CV → accepter (actif=true) ou rejeter (DELETE)`.

### Diagramme 3 — Module nutritionnel
Montrer la chaîne : `aliment → plat_aliment → plat → plan_repas → plan_nutritionnel → client`.

### Diagramme 4 — Module suivi
Montrer `client → historique_poids` et `client → historique_objectif` avec les déclencheurs automatiques.

### Diagramme 5 — Module messagerie
Montrer `professionnel ← message → client` avec les deux sens d'envoi (expediteur = PRO ou CLIENT).
