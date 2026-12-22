package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.entity.User;
import com.jobtrack.dto.request.UserRequestDto;
import com.jobtrack.dto.response.UserResponseDto;

@Mapper(componentModel = "spring")
public interface UserMapper {

    User toEntity(UserRequestDto dto);

    UserResponseDto toResponseDto(User user);
}