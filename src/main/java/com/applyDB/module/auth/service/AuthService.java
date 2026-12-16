package com.applyDB.module.auth.service;

import com.applyDB.module.auth.dto.RegisterRequest;
import com.applyDB.module.auth.dto.RegisterResponse;
import com.applyDB.module.user.dto.CreateUserRequest;
import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public RegisterResponse register(RegisterRequest request) {
        UserResponse user = userService.createUser(new CreateUserRequest(
                request.name(),
                request.email(),
                passwordEncoder.encode(request.password())));

        return new RegisterResponse(user.id(), user.name(), user.email());
    }
}