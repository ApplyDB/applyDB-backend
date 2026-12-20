package com.applyDB.module.template.mapper;

import com.applyDB.module.template.dto.TemplateResponse;
import com.applyDB.module.template.entity.Template;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TemplateMapper {

    @Mapping(target = "ownerId", source = "userId")
    @Mapping(target = "fields", source = "structure.fields")
    @Mapping(target = "description", source = "description", defaultValue = "")
    TemplateResponse toResponse(Template template);
}