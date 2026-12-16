package com.applyDB.module.user.service;

import com.applyDB.module.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public CustomUserDetails loadUserByUsername(String email) {
        return userRepository.findByEmail(email)
                .map(u -> new CustomUserDetails(u.getId(), u.getEmail(), u.getPassword(), u.isEnabled()))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
