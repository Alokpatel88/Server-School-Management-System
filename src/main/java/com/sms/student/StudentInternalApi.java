package com.sms.student;

import java.util.List;

public interface StudentInternalApi {
    StudentSummary getStudentSummary(Long studentId);
    List<StudentSummary> getStudentsByClass(String classCode);
    void updateFeeSummary(Long studentId, FeeSummaryRequest request);
}
