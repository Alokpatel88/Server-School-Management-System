package com.sms.academic.service;

import com.sms.academic.api.dto.AcademicDto.*;
import com.sms.academic.domain.*;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.student.StudentInternalApi;
import com.sms.student.StudentSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResultService {

    private final StudentMarkRepository markRepository;
    private final ExamRepository examRepository;
    private final SubjectRepository subjectRepository;
    private final StudentInternalApi studentInternalApi;

    /** Upsert (create or update) a single student's marks for a subject in an exam */
    @Transactional
    public MarkResponse saveMark(MarkEntryRequest req) {
        Exam exam = examRepository.findById(req.examId())
                .orElseThrow(() -> new ResourceNotFoundException("Exam", req.examId()));
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject", req.subjectId()));

        BigDecimal maxMarks = req.maxMarks() != null ? req.maxMarks() : subject.getMaxMarks();
        BigDecimal obtained = req.absent() ? BigDecimal.ZERO : req.marksObtained();
        if (obtained.compareTo(maxMarks) > 0) {
            throw new BusinessException("INVALID_MARKS",
                    "Marks obtained (" + obtained + ") cannot exceed max marks (" + maxMarks + ")", HttpStatus.BAD_REQUEST);
        }

        StudentMark entity = markRepository
                .findByExamIdAndStudentIdAndSubjectId(exam.getId(), req.studentId(), subject.getId())
                .orElseGet(() -> StudentMark.builder()
                        .examId(exam.getId())
                        .studentId(req.studentId())
                        .subjectId(subject.getId())
                        .build());

        entity.setMarksObtained(obtained);
        entity.setMaxMarks(maxMarks);
        entity.setAbsent(req.absent());
        entity.setGrade(req.absent() ? "AB" : computeCbseGrade(obtained, maxMarks));
        entity.setRemarks(req.remarks());

        return MarkResponse.from(markRepository.save(entity), subject);
    }

    /** Bulk enter or update marks for an entire class for a given exam + subject */
    @Transactional
    public List<MarkResponse> saveBulkMarks(BulkMarksRequest req) {
        List<MarkResponse> responses = new ArrayList<>();
        for (StudentMarkEntry entry : req.entries()) {
            responses.add(saveMark(new MarkEntryRequest(
                    req.examId(), entry.studentId(), req.subjectId(),
                    entry.marksObtained(), req.maxMarks(), entry.absent(), entry.remarks()
            )));
        }
        return responses;
    }

    @Transactional
    public MarkResponse updateMarkById(Long markId, BigDecimal marksObtained, boolean absent, String remarks) {
        StudentMark m = markRepository.findById(markId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentMark", markId));
        Subject subj = subjectRepository.findById(m.getSubjectId()).orElse(null);
        BigDecimal obtained = absent ? BigDecimal.ZERO : marksObtained;
        if (obtained.compareTo(m.getMaxMarks()) > 0) {
            throw new BusinessException("INVALID_MARKS",
                    "Marks obtained cannot exceed max marks (" + m.getMaxMarks() + ")", HttpStatus.BAD_REQUEST);
        }
        m.setMarksObtained(obtained);
        m.setAbsent(absent);
        m.setGrade(absent ? "AB" : computeCbseGrade(obtained, m.getMaxMarks()));
        m.setRemarks(remarks);
        return MarkResponse.from(markRepository.save(m), subj);
    }

    /** Complete Exam Report Card for one student (with subject marks, grade, pass/fail, and class rank) */
    @Transactional(readOnly = true)
    public StudentReportCardResponse getStudentReportCard(Long studentId, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", examId));
        StudentSummary student = studentInternalApi.getStudentSummary(studentId);
        List<StudentMark> marks = markRepository.findByExamIdAndStudentId(examId, studentId);
        Map<Long, Subject> subjectMap = loadSubjectsMap(marks);

        // Compute class rank from all marks recorded for this exam
        Integer rank = computeStudentRankInExam(examId, studentId);
        return buildReportCard(student, exam, marks, subjectMap, rank);
    }

    /** Consolidated Academic Year Result (Class Tests + Quarterly + Half-Yearly + Yearly) */
    @Transactional(readOnly = true)
    public ConsolidatedYearResultResponse getConsolidatedYearResult(Long studentId, Long academicYearId) {
        StudentSummary student = studentInternalApi.getStudentSummary(studentId);
        List<Exam> exams = examRepository.findByAcademicYearIdAndClassCodeIgnoreCaseOrderByStartDateAscIdAsc(
                academicYearId, student.classId());

        List<StudentReportCardResponse> cards = new ArrayList<>();
        BigDecimal grandObtained = BigDecimal.ZERO;
        BigDecimal grandMax = BigDecimal.ZERO;

        for (Exam exam : exams) {
            List<StudentMark> marks = markRepository.findByExamIdAndStudentId(exam.getId(), studentId);
            if (!marks.isEmpty()) {
                Map<Long, Subject> subjectMap = loadSubjectsMap(marks);
                StudentReportCardResponse card = buildReportCard(student, exam, marks, subjectMap, null);
                cards.add(card);
                grandObtained = grandObtained.add(card.totalObtained());
                grandMax = grandMax.add(card.totalMaxMarks());
            }
        }

        double pct = grandMax.compareTo(BigDecimal.ZERO) > 0
                ? Math.round((grandObtained.doubleValue() * 10000.0) / grandMax.doubleValue()) / 100.0
                : 0.0;

        return new ConsolidatedYearResultResponse(
                student.id(), student.admissionNo(), student.fullName(), student.classId(),
                academicYearId, cards, grandObtained, grandMax, pct, computeCbseGrade(grandObtained, grandMax)
        );
    }

    /** Class Result Sheet / Merit List with Ranks, Class Average, Pass/Fail counts */
    @Transactional(readOnly = true)
    public ClassResultSheetResponse getClassResultSheet(String classCode, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", examId));
        List<StudentSummary> classStudents = studentInternalApi.getStudentsByClass(classCode);
        Map<Long, StudentSummary> studentMap = classStudents.stream()
                .collect(Collectors.toMap(StudentSummary::id, Function.identity()));

        List<StudentMark> allMarks = markRepository.findByExamId(examId);
        Map<Long, Subject> subjectMap = loadSubjectsMap(allMarks);
        Map<Long, List<StudentMark>> marksByStudent = allMarks.stream()
                .collect(Collectors.groupingBy(StudentMark::getStudentId));

        List<ClassResultRow> unsorted = new ArrayList<>();
        for (Map.Entry<Long, List<StudentMark>> entry : marksByStudent.entrySet()) {
            StudentSummary st = studentMap.get(entry.getKey());
            if (st == null) continue;
            StudentReportCardResponse card = buildReportCard(st, exam, entry.getValue(), subjectMap, null);
            unsorted.add(new ClassResultRow(
                    0, st.id(), st.admissionNo(), st.fullName(),
                    card.totalObtained(), card.totalMaxMarks(),
                    card.overallPercentage(), card.overallGrade(), card.resultStatus()
            ));
        }

        unsorted.sort(Comparator.comparingDouble(ClassResultRow::percentage).reversed());
        List<ClassResultRow> ranked = new ArrayList<>();
        int passed = 0, failed = 0;
        double sumPct = 0.0, highest = 0.0;
        for (int i = 0; i < unsorted.size(); i++) {
            ClassResultRow r = unsorted.get(i);
            ranked.add(new ClassResultRow(
                    i + 1, r.studentId(), r.admissionNo(), r.studentName(),
                    r.totalObtained(), r.totalMaxMarks(), r.percentage(), r.grade(), r.resultStatus()
            ));
            if ("PASS".equals(r.resultStatus())) passed++; else failed++;
            sumPct += r.percentage();
            if (r.percentage() > highest) highest = r.percentage();
        }

        double avg = ranked.isEmpty() ? 0.0 : Math.round((sumPct / ranked.size()) * 100.0) / 100.0;
        return new ClassResultSheetResponse(
                classCode, ExamResponse.from(exam), ranked.size(), passed, failed, avg, highest, ranked
        );
    }

    private StudentReportCardResponse buildReportCard(
            StudentSummary student, Exam exam, List<StudentMark> marks,
            Map<Long, Subject> subjectMap, Integer rank) {
        List<MarkResponse> markResponses = marks.stream()
                .map(m -> MarkResponse.from(m, subjectMap.get(m.getSubjectId())))
                .toList();

        BigDecimal totalObt = marks.stream().map(StudentMark::getMarksObtained).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalMax = marks.stream().map(StudentMark::getMaxMarks).reduce(BigDecimal.ZERO, BigDecimal::add);
        double pct = totalMax.compareTo(BigDecimal.ZERO) > 0
                ? Math.round((totalObt.doubleValue() * 10000.0) / totalMax.doubleValue()) / 100.0
                : 0.0;

        long failedSubjects = markResponses.stream().filter(m -> !m.passed()).count();
        String resultStatus = failedSubjects == 0 ? "PASS" : (failedSubjects == 1 ? "COMPARTMENT" : "FAIL");

        return new StudentReportCardResponse(
                student.id(), student.admissionNo(), student.fullName(), student.classId(), student.section(),
                ExamResponse.from(exam), markResponses, totalObt, totalMax, pct,
                computeCbseGrade(totalObt, totalMax), resultStatus, rank
        );
    }

    private Integer computeStudentRankInExam(Long examId, Long studentId) {
        List<StudentMark> all = markRepository.findByExamId(examId);
        if (all.isEmpty()) return null;
        Map<Long, Double> pctByStudent = new HashMap<>();
        Map<Long, List<StudentMark>> grouped = all.stream().collect(Collectors.groupingBy(StudentMark::getStudentId));
        for (Map.Entry<Long, List<StudentMark>> e : grouped.entrySet()) {
            BigDecimal obt = e.getValue().stream().map(StudentMark::getMarksObtained).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal max = e.getValue().stream().map(StudentMark::getMaxMarks).reduce(BigDecimal.ZERO, BigDecimal::add);
            double pct = max.compareTo(BigDecimal.ZERO) > 0 ? obt.doubleValue() / max.doubleValue() : 0.0;
            pctByStudent.put(e.getKey(), pct);
        }
        if (!pctByStudent.containsKey(studentId)) return null;
        double myPct = pctByStudent.get(studentId);
        long higherCount = pctByStudent.values().stream().filter(p -> p > myPct).count();
        return (int) higherCount + 1;
    }

    private Map<Long, Subject> loadSubjectsMap(List<StudentMark> marks) {
        Set<Long> ids = marks.stream().map(StudentMark::getSubjectId).collect(Collectors.toSet());
        return subjectRepository.findAllById(ids).stream().collect(Collectors.toMap(Subject::getId, Function.identity()));
    }

    /** Standard Indian CBSE 9-point grading scale (A1..E) */
    public static String computeCbseGrade(BigDecimal obtained, BigDecimal max) {
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) return "N/A";
        double pct = (obtained.doubleValue() * 100.0) / max.doubleValue();
        if (pct >= 91) return "A1";
        if (pct >= 81) return "A2";
        if (pct >= 71) return "B1";
        if (pct >= 61) return "B2";
        if (pct >= 51) return "C1";
        if (pct >= 41) return "C2";
        if (pct >= 33) return "D";
        return "E";
    }
}
