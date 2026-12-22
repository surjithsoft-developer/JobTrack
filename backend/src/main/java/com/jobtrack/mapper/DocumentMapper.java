
package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.response.DocumentResponseDto;
import com.jobtrack.entity.Document;

@Mapper(componentModel = "spring")
public interface DocumentMapper {

    DocumentResponseDto toResponseDto(Document document);
}
