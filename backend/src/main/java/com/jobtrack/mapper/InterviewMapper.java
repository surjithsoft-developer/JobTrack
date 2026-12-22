package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.request.InterviewRequestDto;
import com.jobtrack.dto.response.InterviewResponseDto;
import com.jobtrack.entity.Interview;

@Mapper(componentModel = "spring")
public interface InterviewMapper {

    Interview toEntity(InterviewRequestDto dto);

    InterviewResponseDto toResponseDto(Interview interview);
}