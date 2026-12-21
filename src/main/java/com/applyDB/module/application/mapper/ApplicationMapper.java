package com.applyDB.module.application.mapper;

import com.applyDB.module.application.dto.ApplicationResponse;
import com.applyDB.module.application.dto.ApplicationSchemaResponse;
import com.applyDB.module.application.entity.Application;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import java.time.Instant;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ApplicationMapper {

    @Mapping(target = "ownerId", source = "userId")
    @Mapping(target = "index", source = "appIndex")
    @Mapping(target = "notes", source = "notes", defaultValue = "")
    @Mapping(target = "schema", expression = "java(toSchemaResponse(application))")
    ApplicationResponse toResponse(Application application);

    /** The snapshot JSON and the template_id column come together in one response object. */
    default ApplicationSchemaResponse toSchemaResponse(Application application) {
        return new ApplicationSchemaResponse(
                application.getTemplateId(),
                application.getSchema().templateName(),
                Instant.parse(application.getSchema().capturedAt()),
                application.getSchema().fields());
    }
}