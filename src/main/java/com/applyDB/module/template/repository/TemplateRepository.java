package com.applyDB.module.template.repository;

import com.applyDB.module.template.entity.Template;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TemplateRepository extends JpaRepository<Template, UUID> {

    Optional<Template> findByIdAndUserId(UUID id, UUID userId);

    List<Template> findAllByUserIdOrderByDefaultTemplateDescCreatedAtDesc(UUID userId);

    Optional<Template> findByUserIdAndDefaultTemplateTrue(UUID userId);

    long countByUserId(UUID userId);
}