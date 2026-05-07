package com.banking.repository;


import com.banking.model.Transaction;
import com.banking.enums.TypeTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    List<Transaction> findByCompteIdOrderByCreatedAtDesc(UUID compteId);
    List<Transaction> findByCompteIdAndTypeTransactionOrderByCreatedAtDesc(
        UUID compteId, TypeTransaction type, Pageable pageable);
}