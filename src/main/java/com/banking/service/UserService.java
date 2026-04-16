package com.banking.service;

import com.banking.model.User;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User createUser(User user) {
        if (userRepository.existsByEmail(user.getEmail()))
            throw new RuntimeException("Email déjà utilisé : " + user.getEmail());
        if (userRepository.existsByPhoneNumber(user.getPhoneNumber()))
            throw new RuntimeException("Téléphone déjà utilisé : " + user.getPhoneNumber());
        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
