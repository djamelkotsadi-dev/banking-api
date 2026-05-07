package com.banking.model;

import com.banking.enums.Banque;
import com.banking.enums.StatutCompte;
import com.banking.enums.TypeCompte;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "comptes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Compte {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private Utilisateur utilisateur;

    @Column(name = "numero_compte", unique = true, nullable = false, length = 25)
    private String numeroCompte;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_compte", nullable = false)
    private TypeCompte typeCompte;

    @Enumerated(EnumType.STRING)
    @Column(name = "banque", nullable = false)
    private Banque banque;

    @Builder.Default
    private BigDecimal solde = BigDecimal.ZERO;

    @Column(length = 5)
    @Builder.Default
    private String devise = "XAF";

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private StatutCompte statut = StatutCompte.ACTIF;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "compte", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Transaction> transactions;
}