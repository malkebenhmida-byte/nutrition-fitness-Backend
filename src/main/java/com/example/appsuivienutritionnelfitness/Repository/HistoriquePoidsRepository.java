package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.HistoriquePoids;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface HistoriquePoidsRepository
        extends JpaRepository<HistoriquePoids, Integer> {

    /** Toutes les mesures d'un client, du plus récent au plus ancien. */
    List<HistoriquePoids> findByClientIdOrderByDateMesureDesc(Integer clientId);

    /** Mesures d'un client sur une période donnée, ordre chronologique. */
    List<HistoriquePoids> findByClientIdAndDateMesureBetweenOrderByDateMesureAsc(
            Integer clientId,
            LocalDateTime debut,
            LocalDateTime fin);

    /** Dernière mesure enregistrée pour un client. */
    HistoriquePoids findFirstByClientIdOrderByDateMesureDesc(Integer clientId);

    /** Nombre de mesures enregistrées pour un client. */
    long countByClientId(Integer clientId);

    /**
     * Variation de poids entre la première et la dernière mesure.
     * Retourne une liste avec [premiereValeur, derniereValeur] pour
     * calculer la différence côté service.
     */
    @Query("""
        SELECT h FROM HistoriquePoids h
        WHERE h.client.id = :clientId
        ORDER BY h.dateMesure ASC
        """)
    List<HistoriquePoids> findAllByClientIdOrderByDateMesureAsc(
            @Param("clientId") Integer clientId);
}
