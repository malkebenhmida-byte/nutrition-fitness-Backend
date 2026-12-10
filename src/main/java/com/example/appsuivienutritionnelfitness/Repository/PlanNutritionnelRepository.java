package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.PlanNutritionnel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlanNutritionnelRepository
        extends JpaRepository<PlanNutritionnel, Integer> {

    /** Le plan le plus récent d'un client — requête explicite. */
    @Query("SELECT p FROM PlanNutritionnel p WHERE p.client.id = :clientId " +
           "ORDER BY p.dateCreation DESC")
    Optional<PlanNutritionnel> findLatestByClientId(@Param("clientId") Integer clientId);

    /** Tous les plans d'un client — requête explicite. */
    @Query("SELECT p FROM PlanNutritionnel p WHERE p.client.id = :clientId " +
           "ORDER BY p.dateCreation DESC")
    List<PlanNutritionnel> findAllByClientId(@Param("clientId") Integer clientId);
}
