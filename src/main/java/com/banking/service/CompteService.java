package com.banking.service;

import com.banking.dto.request.CreateCompteRequest;
import com.banking.dto.response.CompteResponse;
import com.banking.model.Compte;
import com.banking.model.Utilisateur;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.CompteRepository;
import com.banking.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CompteService {

    private final CompteRepository compteRepository;
    private final UtilisateurRepository utilisateurRepository;

    // ─── CREATE ────────────────────────────────────────────────────────────
    @Transactional
    public CompteResponse creerCompte(CreateCompteRequest request) {
        Utilisateur utilisateur = utilisateurRepository.findById(request.getUtilisateurId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable : " + request.getUtilisateurId()));

        Compte compte = Compte.builder()
                .utilisateur(utilisateur)
                .numeroCompte(genererNumeroCompte(request.getBanque().name()))
                .typeCompte(request.getTypeCompte())
                .banque(request.getBanque())
                .devise(request.getDevise() != null ? request.getDevise() : "XAF")
                .build();

        return toResponse(compteRepository.save(compte));
    }

    // ─── READ ALL ──────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<CompteResponse> listerTousComptes() {
        return compteRepository.findAll()
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    // ─── READ BY USER ──────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<CompteResponse> listerComptesParUtilisateur(UUID utilisateurId) {
        if (!utilisateurRepository.existsById(utilisateurId)) {
            throw new ResourceNotFoundException("Utilisateur introuvable : " + utilisateurId);
        }
        return compteRepository.findByUtilisateurId(utilisateurId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    // ─── READ ONE ──────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public CompteResponse obtenirCompte(UUID id) {
        return toResponse(findOrThrow(id));
    }

    // ─── HELPER ────────────────────────────────────────────────────────────
    public Compte findOrThrow(UUID id) {
        return compteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Compte introuvable avec l'ID : " + id));
    }

    private String genererNumeroCompte(String prefixBanque) {
        String numero;
        do {
            numero = prefixBanque.substring(0, Math.min(3, prefixBanque.length())).toUpperCase()
                    + (System.currentTimeMillis() % 10_000_000_000L);
        } while (compteRepository.existsByNumeroCompte(numero));
        return numero;
    }

    public CompteResponse toResponse(Compte c) {
        return CompteResponse.builder()
                .id(c.getId())
                .utilisateurId(c.getUtilisateur().getId())
                .nomProprietaire(c.getUtilisateur().getNom())
                .prenomProprietaire(c.getUtilisateur().getPrenom())
                .numeroCompte(c.getNumeroCompte())
                .typeCompte(c.getTypeCompte())
                .banque(c.getBanque())
                .solde(c.getSolde())
                .devise(c.getDevise())
                .statut(c.getStatut())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
