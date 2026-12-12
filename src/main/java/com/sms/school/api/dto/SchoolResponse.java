package com.sms.school.api.dto;

import com.sms.school.domain.School;

import java.time.Instant;

public record SchoolResponse(
        Long id,
        String schoolCode,
        String name,
        String board,
        String affiliationNo,
        String principalName,
        String email,
        String phone,
        String website,
        String address,
        String city,
        String state,
        String pincode,
        String subscriptionPlan,
        String status,
        Instant createdAt
) {
    public static SchoolResponse from(School s) {
        return new SchoolResponse(
                s.getId(), s.getSchoolCode(), s.getName(), s.getBoard(), s.getAffiliationNo(),
                s.getPrincipalName(), s.getEmail(), s.getPhone(), s.getWebsite(), s.getAddress(),
                s.getCity(), s.getState(), s.getPincode(), s.getSubscriptionPlan(), s.getStatus(),
                s.getCreatedAt()
        );
    }
}
