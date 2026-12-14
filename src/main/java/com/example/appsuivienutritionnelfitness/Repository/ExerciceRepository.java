package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Exercice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExerciceRepository extends JpaRepository<Exercice, Integer> {
    List<Exercice> findByNiveau(String niveau);

    /** Recherche par nom (insensible à la casse) — catalogue côté client (US19). */
    List<Exercice> findByNomContainingIgnoreCase(String nom);

    /** Recherche par nom + niveau (insensible à la casse). */
    List<Exercice> findByNomContainingIgnoreCaseAndNiveauIgnoreCase(String nom, String niveau);

    /** Catalogue complet (US19). */
    List<Exercice> findAllByOrderByIdAsc();

    boolean existsByNom(String nom);

    Optional<Exercice> findByNom(String nom);
}
