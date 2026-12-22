package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.request.ApplicationNoteRequestDto;
import com.jobtrack.dto.response.ApplicationNoteResponseDto;
import com.jobtrack.entity.ApplicationNote;

@Mapper(componentModel = "spring")
public interface ApplicationNoteMapper {

    ApplicationNote toEntity(ApplicationNoteRequestDto dto);

    ApplicationNoteResponseDto toResponseDto(ApplicationNote note);
}