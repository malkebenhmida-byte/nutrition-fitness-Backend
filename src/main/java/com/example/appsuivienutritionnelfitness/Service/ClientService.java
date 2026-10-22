package com.example.appsuivienutritionnelfitness.Service;

import com.example.appsuivienutritionnelfitness.Entity.Client;
import com.example.appsuivienutritionnelfitness.Repository.ClientRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
@Service
public class ClientService {

    private final ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    // Consulter tous les clients
    public List<Client> getAllClients() {
        return clientRepository.findAll();
    }

    // Consulter un client par son ID
    public Optional<Client> getClientById(Integer id) {
        return clientRepository.findById(id);
    }

    // Consulter un client par son email
    public Optional<Client> getClientByEmail(String email) {
        return clientRepository.findByEmail(email);
    }

    // Enregistrer un client
    public Client saveClient(Client client) {
        return clientRepository.save(client);
    }

    // Modifier un client
    public Client updateClient(Integer id, Client clientDetails) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client introuvable"));

        client.setNom(clientDetails.getNom());
        client.setPrenom(clientDetails.getPrenom());
        client.setEmail(clientDetails.getEmail());
        client.setNumTel(clientDetails.getNumTel());
        client.setAge(clientDetails.getAge());
        client.setSexe(clientDetails.getSexe());
        client.setPoids(clientDetails.getPoids());
        client.setTaille(clientDetails.getTaille());

        return clientRepository.save(client);
    }

    // Supprimer un client
    public void deleteClient(Integer id) {
        clientRepository.deleteById(id);
    }
}
