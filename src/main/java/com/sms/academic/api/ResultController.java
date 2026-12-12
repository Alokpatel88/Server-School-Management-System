package com.sms.academic.api;

import com.sms.academic.api.dto.AcademicDto.*;
import com.sms.academic.service.ResultService;
import com.sms.shared.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/results")
@RequiredArgsConstructor
public class ResultController {

    private final ResultService resultService;

    @PostMapping("/marks")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<MarkResponse> saveMark(@Valid @RequestBody MarkEntryRequest request) {
        return ApiResponse.ok("Marks saved", resultService.saveMark(request));
    }

    @PostMapping("/marks/bulk")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<List<MarkResponse>> saveBulkMarks(@Valid @RequestBody BulkMarksRequest request) {
        return ApiResponse.ok("Bulk marks saved", resultService.saveBulkMarks(request));
    }

    @PutMapping("/marks/{markId}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<MarkResponse> updateMark(
            @PathVariable Long markId,
            @RequestParam BigDecimal marksObtained,
            @RequestParam(defaultValue = "false") boolean absent,
            @RequestParam(required = false) String remarks) {
        return ApiResponse.ok("Marks updated", resultService.updateMarkById(markId, marksObtained, absent, remarks));
    }

    /** Complete Exam Report Card (subject-wise marks, CBSE grades, pass/fail, class rank) */
    @GetMapping("/student/{studentId}/exam/{examId}")
    public ApiResponse<StudentReportCardResponse> getReportCard(
            @PathVariable Long studentId,
            @PathVariable Long examId) {
        return ApiResponse.ok(resultService.getStudentReportCard(studentId, examId));
    }

    /** Consolidated Academic Year Result (Class Tests + Quarterly + Half-Yearly + Yearly) */
    @GetMapping("/student/{studentId}/academic-year/{academicYearId}")
    public ApiResponse<ConsolidatedYearResultResponse> getConsolidatedYearResult(
            @PathVariable Long studentId,
            @PathVariable Long academicYearId) {
        return ApiResponse.ok(resultService.getConsolidatedYearResult(studentId, academicYearId));
    }

    /** Class Result Sheet / Merit List (ranked students, class average, pass/fail stats) */
    @GetMapping("/class/{classCode}/exam/{examId}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<ClassResultSheetResponse> getClassResultSheet(
            @PathVariable String classCode,
            @PathVariable Long examId) {
        return ApiResponse.ok(resultService.getClassResultSheet(classCode, examId));
    }
}
