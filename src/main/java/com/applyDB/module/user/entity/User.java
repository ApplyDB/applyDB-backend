package com.applyDB.module.user.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "users")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // database default uuidv7()
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(length = 255)
    private String password;

    @Column(name = "profile_picture", columnDefinition = "text")
    private String profilePicture;

    @Column(name = "profile_picture_public_id")
    private String profilePicturePublicId;

    @Builder.Default
    @Column(name = "is_enabled", nullable = false)
    private boolean enabled = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public void rename(String name) {
        this.name = name;
    }

    public void changeEmail(String email) {
        this.email = email;
    }

    public void changePassword(String passwordHash) {
        this.password = passwordHash;
    }

    public void changePicture(String url, String publicId) {
        this.profilePicture = url;
        this.profilePicturePublicId = publicId;
    }

    public void removePicture() {
        this.profilePicture = null;
        this.profilePicturePublicId = null;
    }
}
