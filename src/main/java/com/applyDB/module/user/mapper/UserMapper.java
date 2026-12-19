package com.applyDB.module.user.mapper;

import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    UserResponse toResponse(User user);
}