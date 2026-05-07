package com.banking.dto.response;

import com.banking.enums.Banque;
import com.banking.enums.StatutCompte;
import com.banking.enums.TypeCompte;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class CompteResponse {
    private UUID id;
    private UUID utilisateurId;
    private String nomProprietaire;
    private String prenomProprietaire;
    private String numeroCompte;
    private TypeCompte typeCompte;
    private Banque banque;
    private BigDecimal solde;
    private String devise;
    private StatutCompte statut;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}