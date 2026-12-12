package com.sms.session.service;

import com.sms.session.api.dto.SessionDto.*;
import com.sms.session.domain.ClassSession;
import com.sms.session.domain.ClassSessionRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import com.sms.student.AttendanceInternalApi;
import com.sms.student.SessionAttendanceSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final ClassSessionRepository sessionRepository;
    private final AttendanceInternalApi attendanceInternalApi;

    @Transactional
    public SessionResponse create(SessionRequest req) {
        validateSchedule(req.classCode(), req.section(), req.teacherId(), req.classroom(),
                req.sessionDate(), req.startTime(), req.endTime(), null);

        ClassSession saved = sessionRepository.save(ClassSession.builder()
                .academicYearId(req.academicYearId())
                .classCode(req.classCode().trim())
                .section(req.section() != null && !req.section().isBlank() ? req.section().trim().toUpperCase() : null)
                .batchName(req.batchName())
                .subjectId(req.subjectId())
                .teacherId(req.teacherId())
                .classroom(req.classroom() != null ? req.classroom().trim() : null)
                .sessionDate(req.sessionDate())
                .startTime(req.startTime())
                .endTime(req.endTime())
                .status("SCHEDULED")
                .remarks(req.remarks())
                .build());
        return SessionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public SessionResponse getById(Long id) {
        return SessionResponse.from(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<SessionResponse> list(
            String classCode, Long teacherId, String status,
            LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        String cls = (classCode != null && !classCode.isBlank()) ? classCode.trim() : null;
        String st = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : null;
        Specification<ClassSession> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cls != null) {
                predicates.add(cb.equal(cb.lower(root.get("classCode")), cls.toLowerCase()));
            }
            if (teacherId != null) {
                predicates.add(cb.equal(root.get("teacherId"), teacherId));
            }
            if (st != null) {
                predicates.add(cb.equal(cb.upper(root.get("status")), st.toUpperCase()));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("sessionDate"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("sessionDate"), toDate));
            }
            query.orderBy(cb.desc(root.get("sessionDate")), cb.asc(root.get("startTime")));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<ClassSession> page = sessionRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(SessionResponse::from));
    }

    @Transactional
    public SessionResponse update(Long id, SessionRequest req) {
        ClassSession s = findOrThrow(id);
        if ("CANCELLED".equals(s.getStatus()) || "RESCHEDULED".equals(s.getStatus())) {
            throw new BusinessException("SESSION_IMMUTABLE",
                    "Cannot edit a " + s.getStatus() + " session.", HttpStatus.CONFLICT);
        }

        validateSchedule(req.classCode(), req.section(), req.teacherId(), req.classroom(),
                req.sessionDate(), req.startTime(), req.endTime(), id);

        s.setAcademicYearId(req.academicYearId());
        s.setClassCode(req.classCode().trim());
        s.setSection(req.section() != null && !req.section().isBlank() ? req.section().trim().toUpperCase() : null);
        s.setBatchName(req.batchName());
        s.setSubjectId(req.subjectId());
        s.setTeacherId(req.teacherId());
        s.setClassroom(req.classroom() != null ? req.classroom().trim() : null);
        s.setSessionDate(req.sessionDate());
        s.setStartTime(req.startTime());
        s.setEndTime(req.endTime());
        s.setRemarks(req.remarks());

        return SessionResponse.from(sessionRepository.save(s));
    }

    /** Reschedules a session by marking the old one RESCHEDULED and creating a linked new session */
    @Transactional
    public SessionResponse reschedule(Long id, RescheduleSessionRequest req) {
        ClassSession oldSession = findOrThrow(id);
        if ("CANCELLED".equals(oldSession.getStatus()) || "RESCHEDULED".equals(oldSession.getStatus())) {
            throw new BusinessException("SESSION_IMMUTABLE",
                    "Cannot reschedule a " + oldSession.getStatus() + " session.", HttpStatus.CONFLICT);
        }

        Long teacherId = req.newTeacherId() != null ? req.newTeacherId() : oldSession.getTeacherId();
        String room = req.newClassroom() != null ? req.newClassroom().trim() : oldSession.getClassroom();

        validateSchedule(oldSession.getClassCode(), oldSession.getSection(), teacherId, room,
                req.newDate(), req.newStartTime(), req.newEndTime(), id);

        oldSession.setStatus("RESCHEDULED");
        oldSession.setCancellationReason(req.reason() != null ? req.reason() : "Rescheduled");
        sessionRepository.save(oldSession);

        ClassSession replacement = sessionRepository.save(ClassSession.builder()
                .academicYearId(oldSession.getAcademicYearId())
                .classCode(oldSession.getClassCode())
                .section(oldSession.getSection())
                .batchName(oldSession.getBatchName())
                .subjectId(oldSession.getSubjectId())
                .teacherId(teacherId)
                .classroom(room)
                .sessionDate(req.newDate())
                .startTime(req.newStartTime())
                .endTime(req.newEndTime())
                .status("SCHEDULED")
                .rescheduledFromId(oldSession.getId())
                .remarks(req.reason())
                .build());

        return SessionResponse.from(replacement);
    }

    @Transactional
    public SessionResponse cancel(Long id, CancelSessionRequest req) {
        ClassSession s = findOrThrow(id);
        if ("COMPLETED".equals(s.getStatus())) {
            throw new BusinessException("SESSION_COMPLETED", "Completed session cannot be cancelled.", HttpStatus.CONFLICT);
        }
        s.setStatus("CANCELLED");
        s.setCancellationReason(req != null ? req.reason() : "Cancelled by admin");
        return SessionResponse.from(sessionRepository.save(s));
    }

    @Transactional
    public SessionResponse updateStatus(Long id, String status) {
        ClassSession s = findOrThrow(id);
        s.setStatus(status.trim().toUpperCase());
        return SessionResponse.from(sessionRepository.save(s));
    }

    /** Soft-deletes only if no attendance is linked; otherwise forces cancellation to preserve audit history */
    @Transactional
    public void softDelete(Long id) {
        ClassSession s = findOrThrow(id);
        if (attendanceInternalApi.hasAttendanceForSession(id)) {
            throw new BusinessException("SESSION_HAS_ATTENDANCE",
                    "Cannot delete session with recorded attendance. Cancel it instead.", HttpStatus.CONFLICT);
        }
        sessionRepository.delete(s);
    }

    @Transactional(readOnly = true)
    public List<SessionAttendanceSummary> getSessionAttendance(Long sessionId) {
        findOrThrow(sessionId);
        return attendanceInternalApi.getAttendanceBySession(sessionId);
    }

    private void validateSchedule(
            String classCode, String section, Long teacherId, String classroom,
            LocalDate date, LocalTime start, LocalTime end, Long excludeId) {
        if (!end.isAfter(start)) {
            throw new BusinessException("INVALID_TIME_RANGE", "Session endTime must be after startTime.", HttpStatus.BAD_REQUEST);
        }
        if (!sessionRepository.findTeacherConflicts(teacherId, date, start, end, excludeId).isEmpty()) {
            throw new BusinessException("TEACHER_SCHEDULE_CONFLICT",
                    "Teacher is already assigned to another overlapping session on " + date, HttpStatus.CONFLICT);
        }
        if (classroom != null && !classroom.isBlank()
                && !sessionRepository.findClassroomConflicts(classroom.trim(), date, start, end, excludeId).isEmpty()) {
            throw new BusinessException("CLASSROOM_CONFLICT",
                    "Classroom '" + classroom + "' is already booked for an overlapping session.", HttpStatus.CONFLICT);
        }
        String sec = (section != null && !section.isBlank()) ? section.trim() : null;
        if (!sessionRepository.findClassConflicts(classCode.trim(), sec, date, start, end, excludeId).isEmpty()) {
            throw new BusinessException("CLASS_SCHEDULE_CONFLICT",
                    "Class " + classCode + (sec != null ? "-" + sec : "") + " already has an overlapping session.", HttpStatus.CONFLICT);
        }
    }

    private ClassSession findOrThrow(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ClassSession", id));
    }
}
