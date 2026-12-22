
package com.jobtrack.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.request.CompanyRequestDto;
import com.jobtrack.dto.response.CompanyResponseDto;
import com.jobtrack.entity.Company;
import com.jobtrack.exception.CompanyAlreadyExistsException;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.CompanyMapper;
import com.jobtrack.repository.CompanyRepository;

@Service
public class CompanyServiceTest {

    private final CompanyRepository companyRepository;
    private final CompanyMapper companyMapper;

    public CompanyServiceTest(
            CompanyRepository companyRepository,
            CompanyMapper companyMapper) {

        this.companyRepository = companyRepository;
        this.companyMapper = companyMapper;
    }

    @Transactional
    public CompanyResponseDto createCompany(CompanyRequestDto requestDto) {

        String companyName = requestDto.getName().trim();

        if (companyRepository.existsByNameIgnoreCase(companyName)) {
            throw new CompanyAlreadyExistsException(
                    "A company with this name already exists");
        }

        Company company = companyMapper.toEntity(requestDto);
        company.setName(companyName);

        Company savedCompany = companyRepository.save(company);

        return companyMapper.toResponseDto(savedCompany);
    }

    @Transactional(readOnly = true)
    public CompanyResponseDto getCompanyById(Long companyId) {

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Company not found"));

        return companyMapper.toResponseDto(company);
    }

    @Transactional(readOnly = true)
    public List<CompanyResponseDto> getAllCompanies() {

        return companyRepository.findAll()
                .stream()
                .map(companyMapper::toResponseDto)
                .toList();
    }

    @Transactional
    public CompanyResponseDto updateCompany(
            Long companyId,
            CompanyRequestDto requestDto) {

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Company not found"));

        String companyName = requestDto.getName().trim();

        if (companyRepository.existsByNameIgnoreCaseAndIdNot(
                companyName, companyId)) {

            throw new CompanyAlreadyExistsException(
                    "Another company with this name already exists");
        }

        company.setName(companyName);
        company.setWebsite(requestDto.getWebsite());
        company.setIndustry(requestDto.getIndustry());
        company.setLocation(requestDto.getLocation());
        company.setDescription(requestDto.getDescription());

        Company updatedCompany = companyRepository.save(company);

        return companyMapper.toResponseDto(updatedCompany);
    }
}
