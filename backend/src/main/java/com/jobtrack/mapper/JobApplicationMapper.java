package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.request.JobApplicationRequestDto;
import com.jobtrack.dto.response.JobApplicationResponseDto;
import com.jobtrack.entity.JobApplication;

@Mapper(componentModel = "spring")
public interface JobApplicationMapper {

    JobApplication toEntity(JobApplicationRequestDto dto);

    JobApplicationResponseDto toResponseDto(JobApplication application);
}