package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.HistoriqueObjectif;
import com.example.appsuivienutritionnelfitness.Entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface HistoriqueObjectifRepository
        extends JpaRepository<HistoriqueObjectif, Integer> {

    /** Tous les changements d'objectif d'un client, du plus récent. */
    List<HistoriqueObjectif> findByClientIdOrderByDateChangementDesc(Integer clientId);

    /** Dernier objectif enregistré pour un client. */
    HistoriqueObjectif findFirstByClientIdOrderByDateChangementDesc(Integer clientId);

    /** Nombre de fois qu'un client a changé d'objectif. */
    long countByClientId(Integer clientId);

    /** Changements d'objectif d'un client sur une période, ordre chronologique. */
    List<HistoriqueObjectif> findByClientIdAndDateChangementBetweenOrderByDateChangementAsc(
            Integer clientId, LocalDateTime debut, LocalDateTime fin);

    /** Tous les clients ayant actuellement un objectif précis. */
    List<HistoriqueObjectif> findByObjectif(Client.Objectif objectif);
}
