package com.banking.enums;

public enum TypeTransaction {
    DEPOT,
    RETRAIT,
    TRANSFERT_EMIS,    // transfert envoyé (débit du compte source)
    TRANSFERT_RECU     // transfert reçu  (crédit du compte destinataire)
}
