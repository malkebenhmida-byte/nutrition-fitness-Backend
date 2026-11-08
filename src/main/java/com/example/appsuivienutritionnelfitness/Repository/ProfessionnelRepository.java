package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfessionnelRepository extends JpaRepository<Professionnel, Integer> {

    Optional<Professionnel> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<Professionnel> findByResetToken(String resetToken);
}
