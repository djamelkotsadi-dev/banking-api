package com.banking.model;

import com.banking.enums.TypeTransaction;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compte_id", nullable = false)
    @JsonIgnore
    private Compte compte;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_transaction", nullable = false)
    private TypeTransaction typeTransaction;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montant;

    @Column(name = "solde_avant", nullable = false, precision = 15, scale = 2)
    private BigDecimal soldeAvant;

    @Column(name = "solde_apres", nullable = false, precision = 15, scale = 2)
    private BigDecimal soldeApres;

    /**
     * Pour TRANSFERT_EMIS : ID du compte destinataire.
     * Pour TRANSFERT_RECU : ID du compte source.
     */
    @Column(name = "compte_contrepartie_id")
    private UUID compteContrepartieId;

    /**
     * Frais inter-bancaires appliqués (0 si même banque).
     */
    @Column(name = "frais", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal frais = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}