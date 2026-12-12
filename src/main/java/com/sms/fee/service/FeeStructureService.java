package com.sms.fee.service;

import com.sms.fee.api.dto.CreateFeeStructureRequest;
import com.sms.fee.api.dto.FeeStructureResponse;
import com.sms.fee.domain.FeeStructure;
import com.sms.fee.domain.FeeStructureRepository;
import com.sms.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FeeStructureService {

    private final FeeStructureRepository repository;

    @Transactional
    public FeeStructureResponse create(CreateFeeStructureRequest request) {
        FeeStructure saved = repository.save(FeeStructure.builder()
                .academicYearId(request.academicYearId())
                .classId(request.classId().trim())
                .feeType(request.feeType().trim().toUpperCase())
                .amount(request.amount())
                .frequency(request.frequency().trim().toUpperCase())
                .build());
        return FeeStructureResponse.from(saved);
    }

    @Transactional
    public FeeStructureResponse update(Long id, CreateFeeStructureRequest request) {
        FeeStructure fs = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FeeStructure", id));
        fs.setAcademicYearId(request.academicYearId());
        fs.setClassId(request.classId().trim());
        fs.setFeeType(request.feeType().trim().toUpperCase());
        fs.setAmount(request.amount());
        fs.setFrequency(request.frequency().trim().toUpperCase());
        return FeeStructureResponse.from(repository.save(fs));
    }

    @Transactional
    public void delete(Long id) {
        FeeStructure fs = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FeeStructure", id));
        repository.delete(fs);
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> listByClass(String classId) {
        List<FeeStructure> items = (classId != null && !classId.isBlank())
                ? repository.findByClassId(classId)
                : repository.findAll();
        return items.stream().map(FeeStructureResponse::from).toList();
    }
}
