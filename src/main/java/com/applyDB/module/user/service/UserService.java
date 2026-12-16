package com.applyDB.module.user.service;

import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.entity.User;
import com.applyDB.module.user.exception.EmailAlreadyExistsException;
import com.applyDB.module.user.mapper.UserMapper;
import com.applyDB.module.user.repository.UserRepository;
import java.util.Locale;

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
    public UserResponse createUser(String name, String email, String passwordHash) {
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new EmailAlreadyExistsException();
        }
        try {
            // flush now, so a concurrent duplicate fails here and not at commit
            User user = userRepository.saveAndFlush(
                    new User(name.strip(), normalizedEmail, passwordHash));
            return userMapper.toResponse(user);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException cause
                    && EMAIL_INDEX.equalsIgnoreCase(cause.getConstraintName())) {
                throw new EmailAlreadyExistsException();
            }
            throw ex;
        }
    }
}