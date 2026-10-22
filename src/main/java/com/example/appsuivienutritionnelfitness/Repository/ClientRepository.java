package com.example.appsuivienutritionnelfitness.Repository;
import com.example.appsuivienutritionnelfitness.Entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Integer> {

    Optional<Client> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByNumTel(String numTel);

    Optional<Client> findByTokenVerification(String token);

    Optional<Client> findByResetToken(String token);

    Optional<Client> findByGoogleId(String googleId);

    boolean existsByGoogleId(String googleId);

}
