package com.example.appsuivienutritionnelfitness.Service;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Entity.HistoriqueObjectif;
import com.example.appsuivienutritionnelfitness.Entity.HistoriquePoids;
import com.example.appsuivienutritionnelfitness.Repository.HistoriqueObjectifRepository;
import com.example.appsuivienutritionnelfitness.Repository.HistoriquePoidsRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class HistoriqueService {

    private final HistoriquePoidsRepository poidsRepo;
    private final HistoriqueObjectifRepository objectifRepo;

    public HistoriqueService(HistoriquePoidsRepository poidsRepo,
                             HistoriqueObjectifRepository objectifRepo) {
        this.poidsRepo = poidsRepo;
        this.objectifRepo = objectifRepo;
    }

    // ----------------------------------------------------------------
    //  ENREGISTREMENT DES CHANGEMENTS
    // ----------------------------------------------------------------

    /**
     * Enregistre une nouvelle mesure de poids si la valeur a changé.
     * Appelé à l'inscription ET à chaque modification du profil.
     *
     * @param client       le client concerné
     * @param nouveauPoids le nouveau poids à enregistrer
     * @param force        si true, enregistre même si la valeur n'a pas changé
     *                     (utile à l'inscription initiale)
     */
    public void enregistrerPoids(Client client, BigDecimal nouveauPoids, boolean force) {
        if (nouveauPoids == null) return;

        if (!force) {
            // Ne rien enregistrer si le poids n'a pas changé
            HistoriquePoids derniere = poidsRepo
                    .findFirstByClientIdOrderByDateMesureDesc(client.getId());
            if (derniere != null &&
                    derniere.getPoids().compareTo(nouveauPoids) == 0) {
                return;
            }
        }

        HistoriquePoids mesure = new HistoriquePoids(
                client, nouveauPoids, LocalDateTime.now());
        poidsRepo.save(mesure);
    }

    /**
     * Enregistre un changement d'objectif si la valeur a changé.
     * Appelé à l'inscription ET à chaque modification du profil.
     *
     * @param client        le client concerné
     * @param nouvelObjectif le nouvel objectif à enregistrer
     * @param force         si true, enregistre même si la valeur n'a pas changé
     */
    public void enregistrerObjectif(Client client, Client.Objectif nouvelObjectif,
                                    boolean force) {
        if (nouvelObjectif == null) return;

        if (!force) {
            HistoriqueObjectif dernier = objectifRepo
                    .findFirstByClientIdOrderByDateChangementDesc(client.getId());
            if (dernier != null &&
                    dernier.getObjectif() == nouvelObjectif) {
                return;
            }
        }

        HistoriqueObjectif changement = new HistoriqueObjectif(
                client, nouvelObjectif, LocalDateTime.now());
        objectifRepo.save(changement);
    }

    // ----------------------------------------------------------------
    //  LECTURE — HISTORIQUE BRUT
    // ----------------------------------------------------------------

    /** Retourne toutes les mesures de poids d'un client, plus récent en premier. */
    public List<Map<String, Object>> getHistoriquePoids(Integer clientId) {
        return poidsRepo.findByClientIdOrderByDateMesureDesc(clientId)
                .stream()
                .map(h -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", h.getId());
                    m.put("poids", h.getPoids());
                    m.put("dateMesure", h.getDateMesure());
                    m.put("note", h.getNote());
                    return m;
                })
                .collect(Collectors.toList());
    }

    /**
     * Retourne les mesures de poids d'un client sur les N derniers jours,
     * ordre chronologique (adapté pour les graphiques).
     */
    public List<Map<String, Object>> getHistoriquePoidsParPeriode(
            Integer clientId, int jours) {

        LocalDateTime debut = LocalDateTime.now().minusDays(jours);
        LocalDateTime fin = LocalDateTime.now();

        return poidsRepo.findByClientIdAndDateMesureBetweenOrderByDateMesureAsc(
                        clientId, debut, fin)
                .stream()
                .map(h -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("poids", h.getPoids());
                    m.put("dateMesure", h.getDateMesure());
                    m.put("note", h.getNote());
                    return m;
                })
                .collect(Collectors.toList());
    }

    /** Retourne tous les changements d'objectif d'un client, plus récent en premier. */
    public List<Map<String, Object>> getHistoriqueObjectif(Integer clientId) {
        return objectifRepo.findByClientIdOrderByDateChangementDesc(clientId)
                .stream()
                .map(h -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", h.getId());
                    m.put("objectif", h.getObjectif().name());
                    m.put("dateChangement", h.getDateChangement());
                    return m;
                })
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    //  STATISTIQUES — pour le professionnel
    // ----------------------------------------------------------------

    /**
     * Calcule les statistiques complètes d'un client :
     * - variation de poids (total, et sur 30 / 90 jours)
     * - poids min / max / actuel
     * - nombre de changements d'objectif
     * - objectif actuel
     * - progression vers l'objectif (en %)
     */
    public Map<String, Object> getStatistiques(Client client) {
        Map<String, Object> stats = new HashMap<>();

        List<HistoriquePoids> toutesLesMesures =
                poidsRepo.findAllByClientIdOrderByDateMesureAsc(client.getId());

        // --- Statistiques poids ---
        if (!toutesLesMesures.isEmpty()) {
            BigDecimal premier = toutesLesMesures.get(0).getPoids();
            BigDecimal dernier = toutesLesMesures
                    .get(toutesLesMesures.size() - 1).getPoids();

            BigDecimal variation = dernier.subtract(premier)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal min = toutesLesMesures.stream()
                    .map(HistoriquePoids::getPoids)
                    .min(BigDecimal::compareTo).orElse(dernier);

            BigDecimal max = toutesLesMesures.stream()
                    .map(HistoriquePoids::getPoids)
                    .max(BigDecimal::compareTo).orElse(dernier);

            stats.put("poidsInitial", premier);
            stats.put("poidsActuel", dernier);
            stats.put("variationTotale", variation);
            stats.put("poidsMin", min);
            stats.put("poidsMax", max);
            stats.put("nombreMesures", toutesLesMesures.size());

            // Variation sur 30 jours
            LocalDateTime il30Jours = LocalDateTime.now().minusDays(30);
            toutesLesMesures.stream()
                    .filter(h -> !h.getDateMesure().isBefore(il30Jours))
                    .findFirst()
                    .ifPresent(premier30j -> {
                        BigDecimal var30 = dernier.subtract(premier30j.getPoids())
                                .setScale(2, RoundingMode.HALF_UP);
                        stats.put("variation30Jours", var30);
                    });

            // Variation sur 90 jours
            LocalDateTime il90Jours = LocalDateTime.now().minusDays(90);
            toutesLesMesures.stream()
                    .filter(h -> !h.getDateMesure().isBefore(il90Jours))
                    .findFirst()
                    .ifPresent(premier90j -> {
                        BigDecimal var90 = dernier.subtract(premier90j.getPoids())
                                .setScale(2, RoundingMode.HALF_UP);
                        stats.put("variation90Jours", var90);
                    });

            // Progression vers l'objectif (si objectif est de perdre ou gagner du poids)
            if (client.getObjectif() != null) {
                double progressionPct = calculerProgression(
                        client.getObjectif(), premier, dernier);
                stats.put("progressionObjectifPct", progressionPct);
                stats.put("objectifAtteint", progressionPct >= 100.0);
            }
        } else {
            // Pas de mesures → afficher le poids actuel du profil comme seule donnée
            if (client.getPoids() != null) {
                stats.put("poidsActuel", client.getPoids());
            }
            stats.put("nombreMesures", 0);
        }

        // --- Statistiques objectif ---
        long nbChangementsObjectif = objectifRepo.countByClientId(client.getId());
        stats.put("nombreChangementsObjectif", nbChangementsObjectif);

        HistoriqueObjectif dernierObjectif = objectifRepo
                .findFirstByClientIdOrderByDateChangementDesc(client.getId());
        if (dernierObjectif != null) {
            stats.put("objectifActuel", dernierObjectif.getObjectif().name());
            stats.put("dateChangementObjectif", dernierObjectif.getDateChangement());
        } else if (client.getObjectif() != null) {
            stats.put("objectifActuel", client.getObjectif().name());
        }

        return stats;
    }

    /**
     * Calcule la progression vers l'objectif en pourcentage.
     * - Pour perdre du poids : progression = (initial - actuel) / (initial * 0.05) * 100
     *   (on considère -5% du poids initial comme objectif référence)
     * - Pour gagner du poids : pareil dans l'autre sens
     * - Pour maintenir : plus la variation est faible, plus c'est bon
     */
    private double calculerProgression(Client.Objectif objectif,
                                       BigDecimal initial, BigDecimal actuel) {
        if (initial == null || actuel == null ||
                initial.compareTo(BigDecimal.ZERO) == 0) return 0.0;

        double i = initial.doubleValue();
        double a = actuel.doubleValue();
        double cible5pct = i * 0.05; // 5% du poids initial comme objectif de référence

        return switch (objectif) {
            case perdre_poids -> {
                double perte = i - a;
                yield perte <= 0 ? 0.0
                        : Math.min(100.0, (perte / cible5pct) * 100.0);
            }
            case gagne_poids -> {
                double gain = a - i;
                yield gain <= 0 ? 0.0
                        : Math.min(100.0, (gain / cible5pct) * 100.0);
            }
            case maintenir_masse -> {
                double ecart = Math.abs(a - i);
                yield ecart <= 1.0 ? 100.0
                        : Math.max(0.0, 100.0 - (ecart / cible5pct) * 100.0);
            }
            default -> 0.0;
        };
    }
}
