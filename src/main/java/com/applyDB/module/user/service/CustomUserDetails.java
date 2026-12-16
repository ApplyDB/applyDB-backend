package com.applyDB.module.user.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class CustomUserDetails implements UserDetails, CredentialsContainer {

    private final UUID id;
    private final String email;
    private final boolean enabled;
    private String passwordHash;

    public CustomUserDetails(UUID id, String email, String passwordHash, boolean enabled) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.enabled = enabled;
    }

    public UUID getId() { return id; }

    @Override public String getUsername() { return email; }

    @Override public String getPassword() { return passwordHash; }

    @Override public boolean isEnabled() { return enabled; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(); }

    @Override public void eraseCredentials() { passwordHash = null; }
}
