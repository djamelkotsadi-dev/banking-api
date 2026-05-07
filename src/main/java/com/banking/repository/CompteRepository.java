package com.banking.repository;

import com.banking.model.Compte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CompteRepository extends JpaRepository<Compte, UUID> {
    List<Compte> findByUtilisateurId(UUID utilisateurId);
    boolean existsByNumeroCompte(String numeroCompte);
}
