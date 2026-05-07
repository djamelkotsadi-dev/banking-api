package com.banking;
 
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
 
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Démarrage du contexte Spring")
class BankingApiApplicationTests {
 
    @Test
    @DisplayName("Le contexte Spring démarre sans erreur")
    void contextLoads() { }
}
