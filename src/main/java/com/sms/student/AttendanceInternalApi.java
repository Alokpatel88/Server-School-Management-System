package com.sms.student;

import java.util.List;

/**
 * PUBLIC MODULE API (Spring Modulith Root Package).
 * Allows the 'session' module to inspect session-wise attendance without touching student repositories.
 */
public interface AttendanceInternalApi {
    List<SessionAttendanceSummary> getAttendanceBySession(Long sessionId);
    boolean hasAttendanceForSession(Long sessionId);
}
