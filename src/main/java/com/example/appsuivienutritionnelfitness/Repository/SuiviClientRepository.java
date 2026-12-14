package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import com.example.appsuivienutritionnelfitness.Entity.StatutSuivi;
import com.example.appsuivienutritionnelfitness.Entity.SuiviClient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SuiviClientRepository extends JpaRepository<SuiviClient, Integer> {

    /** Professionnels dont le suivi est ACTIF pour ce client. */
    @Query("SELECT DISTINCT s.professionnel FROM SuiviClient s " +
           "WHERE s.client.id = :clientId AND s.statut = :statut")
    List<Professionnel> findProsActifs(@Param("clientId") Integer clientId,
                                       @Param("statut") StatutSuivi statut);
}
