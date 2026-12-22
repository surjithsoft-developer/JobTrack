
package com.jobtrack.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jobtrack.dto.response.ActivityLogResponseDto;
import com.jobtrack.entity.ActivityLog;

@Mapper(componentModel = "spring")
public interface ActivityLogMapper {

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "entityType", target = "entityType")
    @Mapping(source = "entityId", target = "entityId")
    ActivityLogResponseDto toResponseDto(ActivityLog activityLog);
}
