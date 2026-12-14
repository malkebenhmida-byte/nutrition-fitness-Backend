package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.ActiviteSportive;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ActiviteRepository extends JpaRepository<ActiviteSportive, Integer> {

    /** Journal sportif d'un client, du plus récent au plus ancien (US22). */
    List<ActiviteSportive> findByClientIdOrderByDateActiviteDesc(Integer clientId);

    /** Activités d'un client sur une période, du plus récent au plus ancien. */
    List<ActiviteSportive> findByClientIdAndDateActiviteBetweenOrderByDateActiviteDesc(
            Integer clientId, LocalDateTime debut, LocalDateTime fin);

    /** Activités d'un client sur une période, ordre chronologique (statistiques). */
    List<ActiviteSportive> findByClientIdAndDateActiviteBetweenOrderByDateActiviteAsc(
            Integer clientId, LocalDateTime debut, LocalDateTime fin);

    /** Nombre total d'activités enregistrées par un client. */
    long countByClientId(Integer clientId);
}
