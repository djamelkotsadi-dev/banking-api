package com.banking.security;

import com.banking.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Service autonome qui charge l'utilisateur depuis la BDD.
 * Extrait de SecurityConfig pour casser la dépendance circulaire :
 *   JwtAuthFilter → UserDetailsService ← SecurityConfig → JwtAuthFilter  (cycle)
 * Désormais :
 *   JwtAuthFilter → UserDetailsServiceImpl  (pas de cycle)
 *   SecurityConfig → UserDetailsServiceImpl (pas de cycle)
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return utilisateurRepository.findByEmail(email)
                .map(user -> User.withUsername(user.getEmail())
                        .password(user.getMotDePasse())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Utilisateur non trouvé : " + email));
    }
}