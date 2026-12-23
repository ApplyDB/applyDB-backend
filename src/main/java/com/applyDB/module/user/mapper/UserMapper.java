package com.applyDB.module.user.mapper;

import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    @Mapping(target = "avatarUrl", source = "profilePicture")
    @Mapping(target = "hasPassword", expression = "java(user.getPassword() != null)")
    UserResponse toResponse(User user);
}