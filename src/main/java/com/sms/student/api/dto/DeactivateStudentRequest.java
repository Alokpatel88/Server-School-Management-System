package com.sms.student.api.dto;

import java.time.LocalDate;

public record DeactivateStudentRequest(
        LocalDate leavingDate,
        String leavingReason,
        String tcNumber,
        String status // LEFT or INACTIVE (defaults to LEFT)
) {}
