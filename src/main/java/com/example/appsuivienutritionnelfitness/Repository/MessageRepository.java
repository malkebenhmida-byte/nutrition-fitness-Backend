package com.example.appsuivienutritionnelfitness.Repository;

import com.example.appsuivienutritionnelfitness.Entity.Message;
import com.example.appsuivienutritionnelfitness.Entity.Professionnel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Integer> {

       /** Toute la conversation entre un pro et un client, ordre chronologique. */
       @Query("SELECT m FROM Message m " +
                     "WHERE m.professionnel.id = :proId AND m.client.id = :clientId " +
                     "ORDER BY m.dateEnvoi ASC")
       List<Message> findConversation(@Param("proId") Integer proId,
                     @Param("clientId") Integer clientId);

       /** Nombre de messages non lus envoyés par le CLIENT à ce pro. */
       @Query("SELECT COUNT(m) FROM Message m " +
                     "WHERE m.professionnel.id = :proId AND m.client.id = :clientId " +
                     "AND m.expediteur = 'CLIENT' AND m.lu = false")
       long countNonLusPro(@Param("proId") Integer proId,
                     @Param("clientId") Integer clientId);

       /** Marquer tous les messages d'un client comme lus (côté pro). */
       @Modifying
       @Query("UPDATE Message m SET m.lu = true " +
                     "WHERE m.professionnel.id = :proId AND m.client.id = :clientId " +
                     "AND m.expediteur = 'CLIENT' AND m.lu = false")
       void marquerLusParPro(@Param("proId") Integer proId,
                     @Param("clientId") Integer clientId);

       /** Nombre de messages non lus envoyés par le PRO à ce client. */
       @Query("SELECT COUNT(m) FROM Message m " +
                     "WHERE m.professionnel.id = :proId AND m.client.id = :clientId " +
                     "AND m.expediteur = 'PRO' AND m.lu = false")
       long countNonLusClient(@Param("proId") Integer proId,
                     @Param("clientId") Integer clientId);

       /**
        * Dernier message d'une conversation (aperçu dans la liste des conversations).
        */
       Optional<Message> findFirstByProfessionnel_IdAndClient_IdOrderByDateEnvoiDesc(
                     Integer professionnelId, Integer clientId);

       /** Pros ayant déjà échangé au moins un message avec ce client. */
       @Query("SELECT DISTINCT m.professionnel FROM Message m WHERE m.client.id = :clientId")
       List<Professionnel> findProsAvecMessages(@Param("clientId") Integer clientId);

       /** Marquer tous les messages du PRO comme lus (côté client). */
       @Modifying
       @Query("UPDATE Message m SET m.lu = true " +
                     "WHERE m.professionnel.id = :proId AND m.client.id = :clientId " +
                     "AND m.expediteur = 'PRO' AND m.lu = false")
       void marquerLusParClient(@Param("proId") Integer proId,
                     @Param("clientId") Integer clientId);
}
