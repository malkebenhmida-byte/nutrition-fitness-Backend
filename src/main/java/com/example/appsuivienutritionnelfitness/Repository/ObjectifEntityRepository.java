package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Objectif;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository pour l'entité Objectif (table de référence).
 * À ne pas confondre avec Client.Objectif (enum).
 */
public interface ObjectifEntityRepository
        extends JpaRepository<Objectif, Integer> {

    Optional<Objectif> findByCode(String code);
}
