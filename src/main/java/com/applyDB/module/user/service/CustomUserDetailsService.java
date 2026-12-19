package com.applyDB.module.user.service;

import com.applyDB.module.user.repository.UserRepository;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public CustomUserDetails loadUserByUsername(String email) {
        return userRepository.findByEmail(email)
                .filter(u -> u.getPassword() != null)
                .map(u -> new CustomUserDetails(u.getId(), u.getEmail(), u.isEnabled(), u.getPassword()))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
