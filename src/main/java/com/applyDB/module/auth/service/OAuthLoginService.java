package com.applyDB.module.auth.service;

import com.applyDB.module.auth.dto.OAuthProfile;
import com.applyDB.module.auth.entity.OAuthAccount;
import com.applyDB.module.auth.exception.OAuthError;
import com.applyDB.module.auth.exception.OAuthLoginException;
import com.applyDB.module.auth.repository.OAuthAccountRepository;
import com.applyDB.module.user.dto.CreateUserRequest;
import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.service.UserService;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OAuthLoginService {

    private final OAuthAccountRepository accountRepository;
    private final UserService userService;

    /** Returns the local user's ID, creating the user on the first sign-in. */
    @Transactional
    public UUID login(OAuthProfile profile) {
        Optional<OAuthAccount> linked = accountRepository
                .findByProviderAndProviderUserId(profile.provider(), profile.providerUserId());

        if (linked.isPresent()) {
            UUID userId = linked.get().getUserId();
            if (!userService.isEnabled(userId)) {
                throw new OAuthLoginException(OAuthError.ACCOUNT_DISABLED);
            }
            return userId;
        }

        if (!profile.emailVerified() || profile.email() == null || profile.email().isBlank()) {
            throw new OAuthLoginException(OAuthError.EMAIL_NOT_VERIFIED);
        }
        // never link to an existing account: emails are not verified at registration
        if (userService.existsByEmail(profile.email())) {
            throw new OAuthLoginException(OAuthError.ACCOUNT_EXISTS);
        }

        UserResponse user = userService.createUser(
                new CreateUserRequest(displayName(profile), profile.email(), null));
        accountRepository.save(OAuthAccount.builder()
                .userId(user.id())
                .provider(profile.provider())
                .providerUserId(profile.providerUserId())
                .build());
        return user.id();
    }

    private static String displayName(OAuthProfile profile) {
        String name = (profile.name() == null || profile.name().isBlank())
                ? profile.email() : profile.name().strip();
        return name.length() > 100 ? name.substring(0, 100) : name;
    }
}