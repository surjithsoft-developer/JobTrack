package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.request.ReminderRequestDto;
import com.jobtrack.dto.response.ReminderResponseDto;
import com.jobtrack.entity.Reminder;

@Mapper(componentModel = "spring")
public interface ReminderMapper {

    Reminder toEntity(ReminderRequestDto dto);

    ReminderResponseDto toResponseDto(Reminder reminder);
}