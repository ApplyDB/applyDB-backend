package com.applyDB.module.user.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.module.user.dto.CreateUserRequest;
import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.entity.User;
import com.applyDB.module.user.exception.EmailAlreadyExistsException;
import com.applyDB.module.user.mapper.UserMapper;
import com.applyDB.module.user.repository.UserRepository;
import com.applyDB.module.user.dto.UpdateProfileRequest;
import java.util.Optional;
import java.util.Locale;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String EMAIL_INDEX = "uq_users_email_lower";

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    /** The password must already be hashed by the caller. */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(email).isPresent()) {
            throw new EmailAlreadyExistsException();
        }
        try {
            User user = userRepository.saveAndFlush(
                    User.builder()
                            .name(request.name().strip())
                            .email(email)
                            .password(request.passwordHash())
                            .build());

            return userMapper.toResponse(user);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException cause
                    && EMAIL_INDEX.equalsIgnoreCase(cause.getConstraintName())) {
                throw new EmailAlreadyExistsException();
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.findByEmail(email.strip().toLowerCase(Locale.ROOT)).isPresent();
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID userId) {
        return userRepository.findById(userId)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(UUID userId) {
        return userRepository.findById(userId).map(User::isEnabled).orElse(false);
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.rename(request.name().strip());
        return userMapper.toResponse(user);
    }

    /** Empty for users who only sign in with Google. */
    @Transactional(readOnly = true)
    public Optional<String> findPasswordHash(UUID userId) {
        return Optional.ofNullable(findUser(userId).getPassword());
    }

    @Transactional
    public void changeEmail(UUID userId, String newEmail) {
        User user = findUser(userId);
        String email = newEmail.strip().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(email)
                .filter(other -> !other.getId().equals(userId))
                .isPresent()) {
            throw new EmailAlreadyExistsException();
        }
        user.changeEmail(email);
        try {
            userRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException cause
                    && EMAIL_INDEX.equalsIgnoreCase(cause.getConstraintName())) {
                throw new EmailAlreadyExistsException();
            }
            throw ex;
        }
    }

    /** The password must already be hashed by the caller. */
    @Transactional
    public void changePassword(UUID userId, String passwordHash) {
        findUser(userId).changePassword(passwordHash);
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}