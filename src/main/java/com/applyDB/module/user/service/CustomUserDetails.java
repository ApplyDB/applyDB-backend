package com.applyDB.module.user.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@RequiredArgsConstructor
@AllArgsConstructor
public class CustomUserDetails implements UserDetails, CredentialsContainer {

    private final UUID id;
    private final String email;
    private final boolean enabled;
    private String passwordHash;

    public UUID getId() { return id; }

    @Override public String getUsername() { return email; }

    @Override public String getPassword() { return passwordHash; }

    @Override public boolean isEnabled() { return enabled; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(); }

    @Override public void eraseCredentials() { passwordHash = null; }
}
