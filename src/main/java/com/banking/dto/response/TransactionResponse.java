package com.banking.dto.response;

import com.banking.enums.TypeTransaction;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class TransactionResponse {
    private UUID id;
    private UUID compteId;
    private String numeroCompte;
    private TypeTransaction typeTransaction;
    private BigDecimal montant;
    private BigDecimal frais;
    private BigDecimal montantTotal;    // montant + frais (pour TRANSFERT_EMIS)
    private BigDecimal soldeAvant;
    private BigDecimal soldeApres;
    private String devise;
    private UUID compteContrepartieId;  // compte destinataire ou source
    private String description;
    private LocalDateTime createdAt;
}
