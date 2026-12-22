package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.response.ApplicationStatusHistoryResponseDto;
import com.jobtrack.entity.ApplicationStatusHistory;

@Mapper(componentModel = "spring")
public interface ApplicationStatusHistoryMapper {

    ApplicationStatusHistoryResponseDto toResponseDto(
            ApplicationStatusHistory history);
}