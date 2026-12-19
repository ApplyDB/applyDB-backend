package com.applyDB.module.template.mapper;

import com.applyDB.module.template.dto.TemplateResponse;
import com.applyDB.module.template.dto.TemplateSummaryResponse;
import com.applyDB.module.template.entity.Template;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TemplateMapper {

    TemplateResponse toResponse(Template template);

    @Mapping(target = "fieldCount", expression = "java(template.getStructure().fields().size())")
    TemplateSummaryResponse toSummary(Template template);
}