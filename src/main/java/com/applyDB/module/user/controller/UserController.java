package com.applyDB.module.user.controller;

import com.applyDB.infrastructure.security.AuthPrincipal;
import com.applyDB.module.user.dto.UpdateProfileRequest;
import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.applyDB.module.user.service.ProfilePictureService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final ProfilePictureService profilePictureService;

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthPrincipal principal) {
        return userService.getById(principal.id());
    }

    @PatchMapping("/me")
    public UserResponse updateProfile(@AuthenticationPrincipal AuthPrincipal principal,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.id(), request);
    }

    @PutMapping(value = "/me/picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse uploadPicture(@AuthenticationPrincipal AuthPrincipal principal,
                                      @RequestParam("file") MultipartFile file) {
        return profilePictureService.upload(principal.id(), file);
    }

    @DeleteMapping("/me/picture")
    public UserResponse removePicture(@AuthenticationPrincipal AuthPrincipal principal) {
        return profilePictureService.remove(principal.id());
    }
}