package com.example.appsuivienutritionnelfitness.Service;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ClientService {

    private final ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    public List<Client> getAllClients() {
        return clientRepository.findAll();
    }

    public Optional<Client> getClientById(Integer id) {
        return clientRepository.findById(id);
    }

    public Optional<Client> getClientByEmail(String email) {
        return clientRepository.findByEmail(email);
    }

    public Client saveClient(Client client) {
        return clientRepository.save(client);
    }

    public Client updateClient(Integer id, Client clientDetails) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client introuvable"));

        client.setNom(clientDetails.getNom());
        client.setPrenom(clientDetails.getPrenom());
        client.setEmail(clientDetails.getEmail());
        client.setNumTel(clientDetails.getNumTel());
        client.setDateNaissance(clientDetails.getDateNaissance());
        client.setSexe(clientDetails.getSexe());
        client.setPoids(clientDetails.getPoids());
        client.setTaille(clientDetails.getTaille());

        return clientRepository.save(client);
    }

    /**
     * Archive le compte : marque le client comme supprimé
     * (archive=true, dateSuppression=now) et efface les
     * données sensibles (mot de passe, tokens, session).
     * Les données nutritionnelles restent accessibles au
     * nutritionniste / coach.
     */
    public void archiverCompte(Client client) {
        client.setArchive(true);
        client.setDateSuppression(LocalDateTime.now());

        // Effacer les données d'authentification sensibles
        client.setMotDePasse("[SUPPRIMÉ]");
        client.setGoogleId(null);
        client.setTokenVerification(null);
        client.setTokenVerificationExpiration(null);
        client.setResetToken(null);
        client.setResetTokenExpiration(null);
        client.setNouvelEmail(null);

        // Anonymiser l'email pour libérer l'unicité
        // (format : supprime_<id>@archive.local)
        client.setEmail("supprime_" + client.getId() + "@archive.local");

        clientRepository.save(client);
    }

    public void deleteClient(Integer id) {
        clientRepository.deleteById(id);
    }
}
