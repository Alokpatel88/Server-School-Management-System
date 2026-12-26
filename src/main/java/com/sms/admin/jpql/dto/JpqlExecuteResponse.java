package com.sms.admin.jpql.dto;

import java.util.List;
import java.util.Map;

public record JpqlExecuteResponse(
        String queryType,
        List< String > columns,
        List< Map< String, Object > > rows,
        int rowCount,
        Integer affectedRows,
        long executionTimeMs
) {}
