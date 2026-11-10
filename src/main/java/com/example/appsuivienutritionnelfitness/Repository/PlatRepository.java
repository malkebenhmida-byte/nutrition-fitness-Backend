package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Plat;
import com.example.appsuivienutritionnelfitness.Entity.TypeRepas;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PlatRepository extends JpaRepository<Plat, Integer> {

    List<Plat> findByActifTrue();

    List<Plat> findByActifTrueAndTypeRepas(TypeRepas typeRepas);

    @Query("SELECT p FROM Plat p WHERE p.actif = true " +
           "AND LOWER(p.nomFr) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Plat> searchByNom(@Param("q") String q);

    @Query("SELECT p FROM Plat p WHERE p.actif = true " +
           "AND p.typeRepas = :type " +
           "AND LOWER(p.nomFr) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Plat> searchByNomAndType(@Param("type") TypeRepas type,
                                  @Param("q") String q);
}
