package com.sms.admin.jpql.dto;

import java.util.List;

public record EntitySchemaDto(
        String entityName,
        List< String > fields
) {}
