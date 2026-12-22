package com.jobtrack.mapper;

import org.mapstruct.Mapper;

import com.jobtrack.dto.request.CompanyRequestDto;
import com.jobtrack.dto.response.CompanyResponseDto;
import com.jobtrack.entity.Company;

@Mapper(componentModel = "spring")
public interface CompanyMapper {

    Company toEntity(CompanyRequestDto dto);

    CompanyResponseDto toResponseDto(Company company);
}