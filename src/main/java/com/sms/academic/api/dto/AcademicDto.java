package com.sms.academic.api.dto;

import com.sms.academic.domain.Exam;
import com.sms.academic.domain.StudentMark;
import com.sms.academic.domain.Subject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class AcademicDto {
    private AcademicDto() {}

    public record SubjectRequest(
            @NotBlank String classCode,
            @NotBlank String subjectCode,
            @NotBlank String name,
            String subjectType,
            @DecimalMin("1.00") BigDecimal maxMarks,
            @DecimalMin("0.00") BigDecimal passingMarks
    ) {}

    public record SubjectResponse(
            Long id,
            String classCode,
            String subjectCode,
            String name,
            String subjectType,
            BigDecimal maxMarks,
            BigDecimal passingMarks,
            boolean defaultSubject,
            boolean active
    ) {
        public static SubjectResponse from(Subject s) {
            return new SubjectResponse(
                    s.getId(), s.getClassCode(), s.getSubjectCode(), s.getName(),
                    s.getSubjectType(), s.getMaxMarks(), s.getPassingMarks(),
                    s.isDefaultSubject(), s.isActive()
            );
        }
    }

    public record ExamRequest(
            @NotNull Long academicYearId,
            @NotBlank String classCode,
            @NotBlank String name,
            @NotBlank
            @Pattern(regexp = "CLASS_TEST|UNIT_TEST|QUARTERLY|HALF_YEARLY|PRE_BOARD|YEARLY",
                    message = "examType must be CLASS_TEST, UNIT_TEST, QUARTERLY, HALF_YEARLY, PRE_BOARD, or YEARLY")
            String examType,
            LocalDate startDate,
            LocalDate endDate,
            String status,
            String remarks
    ) {}

    public record ExamResponse(
            Long id,
            Long academicYearId,
            String classCode,
            String name,
            String examType,
            LocalDate startDate,
            LocalDate endDate,
            String status,
            String remarks
    ) {
        public static ExamResponse from(Exam e) {
            return new ExamResponse(
                    e.getId(), e.getAcademicYearId(), e.getClassCode(), e.getName(),
                    e.getExamType(), e.getStartDate(), e.getEndDate(), e.getStatus(), e.getRemarks()
            );
        }
    }

    public record MarkEntryRequest(
            @NotNull Long examId,
            @NotNull Long studentId,
            @NotNull Long subjectId,
            @NotNull @DecimalMin("0.00") BigDecimal marksObtained,
            @DecimalMin("1.00") BigDecimal maxMarks,
            boolean absent,
            String remarks
    ) {}

    public record BulkMarksRequest(
            @NotNull Long examId,
            @NotNull Long subjectId,
            @DecimalMin("1.00") BigDecimal maxMarks,
            @NotEmpty @Valid List<StudentMarkEntry> entries
    ) {}

    public record StudentMarkEntry(
            @NotNull Long studentId,
            @NotNull @DecimalMin("0.00") BigDecimal marksObtained,
            boolean absent,
            String remarks
    ) {}

    public record MarkResponse(
            Long id,
            Long examId,
            Long studentId,
            Long subjectId,
            String subjectName,
            BigDecimal marksObtained,
            BigDecimal maxMarks,
            double percentage,
            boolean absent,
            boolean passed,
            String grade,
            String remarks
    ) {
        public static MarkResponse from(StudentMark m, Subject subj) {
            double pct = (m.getMaxMarks() != null && m.getMaxMarks().compareTo(BigDecimal.ZERO) > 0)
                    ? Math.round((m.getMarksObtained().doubleValue() * 10000.0) / m.getMaxMarks().doubleValue()) / 100.0
                    : 0.0;
            BigDecimal passThreshold = subj != null ? subj.getPassingMarks() : new BigDecimal("33.00");
            boolean passed = !m.isAbsent() && m.getMarksObtained().compareTo(passThreshold) >= 0;
            return new MarkResponse(
                    m.getId(), m.getExamId(), m.getStudentId(), m.getSubjectId(),
                    subj != null ? subj.getName() : "Subject #" + m.getSubjectId(),
                    m.getMarksObtained(), m.getMaxMarks(), pct,
                    m.isAbsent(), passed, m.getGrade(), m.getRemarks()
            );
        }
    }

    public record StudentReportCardResponse(
            Long studentId,
            String admissionNo,
            String studentName,
            String classCode,
            String section,
            ExamResponse exam,
            List<MarkResponse> subjects,
            BigDecimal totalObtained,
            BigDecimal totalMaxMarks,
            double overallPercentage,
            String overallGrade,
            String resultStatus, // PASS, FAIL, COMPARTMENT
            Integer classRank
    ) {}

    public record ConsolidatedYearResultResponse(
            Long studentId,
            String admissionNo,
            String studentName,
            String classCode,
            Long academicYearId,
            List<StudentReportCardResponse> examResults,
            BigDecimal grandTotalObtained,
            BigDecimal grandTotalMaxMarks,
            double cumulativePercentage,
            String cumulativeGrade
    ) {}

    public record ClassResultRow(
            int rank,
            Long studentId,
            String admissionNo,
            String studentName,
            BigDecimal totalObtained,
            BigDecimal totalMaxMarks,
            double percentage,
            String grade,
            String resultStatus
    ) {}

    public record ClassResultSheetResponse(
            String classCode,
            ExamResponse exam,
            int totalStudentsEvaluated,
            int passedCount,
            int failedCount,
            double classAveragePercentage,
            double highestPercentage,
            List<ClassResultRow> meritList
    ) {}
}
