package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Seance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeanceRepository extends JpaRepository<Seance, Integer> {
    List<Seance> findByClientId(Integer clientId);
    List<Seance> findByProfessionnelId(Integer professionnelId);
    List<Seance> findByClientIdAndProfessionnelId(Integer clientId, Integer professionnelId);
}
