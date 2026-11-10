package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.PlanNutritionnel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlanNutritionnelRepository
        extends JpaRepository<PlanNutritionnel, Integer> {

    /** Le plan le plus récent d'un client. */
    Optional<PlanNutritionnel> findFirstByClientIdOrderByDateCreationDesc(Integer clientId);

    /** Tous les plans d'un client, du plus récent. */
    List<PlanNutritionnel> findByClientIdOrderByDateCreationDesc(Integer clientId);
}
