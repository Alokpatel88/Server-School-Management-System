package com.sms.admin.jpql.dto;

import jakarta.validation.constraints.NotBlank;

public record JpqlExecuteRequest(
        @NotBlank(message = "Query is required")
        String jpql,
        Integer maxResults,
        boolean nativeSql
) {}
