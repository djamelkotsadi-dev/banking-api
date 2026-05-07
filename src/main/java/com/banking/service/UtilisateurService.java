package com.banking.service;

import com.banking.dto.request.RegisterRequest;
import com.banking.dto.request.UpdateUtilisateurRequest;
import com.banking.dto.response.UtilisateurResponse;
import com.banking.model.Utilisateur;
import com.banking.exception.BusinessException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    // ─── CREATE ────────────────────────────────────────────────────────────
    @Transactional
    public UtilisateurResponse creerUtilisateur(RegisterRequest request) {
        if (utilisateurRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Un utilisateur avec l'email '"
                    + request.getEmail() + "' existe déjà.");
        }

        Utilisateur utilisateur = Utilisateur.builder()
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .email(request.getEmail())
                .telephone(request.getTelephone())
                .motDePasse(passwordEncoder.encode(request.getMotDePasse()))
                .build();

        return toResponse(utilisateurRepository.save(utilisateur));
    }

    // ─── READ ALL ──────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<UtilisateurResponse> listerUtilisateurs() {
        return utilisateurRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ─── READ ONE ──────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public UtilisateurResponse obtenirUtilisateur(UUID id) {
        return toResponse(findOrThrow(id));
    }

    // ─── UPDATE ────────────────────────────────────────────────────────────
    @Transactional
    public UtilisateurResponse modifierUtilisateur(UUID id, UpdateUtilisateurRequest request) {
        Utilisateur utilisateur = findOrThrow(id);

        // Vérifier unicité email si modifié
        if (request.getEmail() != null
                && !request.getEmail().equals(utilisateur.getEmail())
                && utilisateurRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("L'email '" + request.getEmail() + "' est déjà utilisé.");
        }

        if (request.getNom() != null)       utilisateur.setNom(request.getNom());
        if (request.getPrenom() != null)    utilisateur.setPrenom(request.getPrenom());
        if (request.getEmail() != null)     utilisateur.setEmail(request.getEmail());
        if (request.getTelephone() != null) utilisateur.setTelephone(request.getTelephone());

        return toResponse(utilisateurRepository.save(utilisateur));
    }

    // ─── DELETE ────────────────────────────────────────────────────────────
    @Transactional
    public void supprimerUtilisateur(UUID id) {
        Utilisateur utilisateur = findOrThrow(id);
        utilisateurRepository.delete(utilisateur);
    }

    // ─── HELPER ────────────────────────────────────────────────────────────
    private Utilisateur findOrThrow(UUID id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l'ID : " + id));
    }

    public UtilisateurResponse toResponse(Utilisateur u) {
        return UtilisateurResponse.builder()
                .id(u.getId())
                .nom(u.getNom())
                .prenom(u.getPrenom())
                .email(u.getEmail())
                .telephone(u.getTelephone())
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt())
                .build();
    }
}