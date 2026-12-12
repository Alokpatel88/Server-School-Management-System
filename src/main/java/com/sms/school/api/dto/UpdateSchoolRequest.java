package com.sms.school.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateSchoolRequest(
        @NotBlank String name,
        String board,
        String affiliationNo,
        String principalName,
        @Email String email,
        String phone,
        String website,
        String address,
        String city,
        String state,
        String pincode,
        String subscriptionPlan
) {}
