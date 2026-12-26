package com.sms.admin.jpql.controller;

import com.sms.admin.jpql.dto.EntitySchemaDto;
import com.sms.admin.jpql.dto.JpqlExecuteRequest;
import com.sms.admin.jpql.dto.JpqlExecuteResponse;
import com.sms.admin.jpql.service.JpqlQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/jpql")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Super Admin JPQL Console", description = "Execute JPQL or Native SQL queries")
public class JpqlQueryController {

    private final JpqlQueryService jpqlQueryService;

    @PostMapping("/execute")
    @Operation(summary = "Execute any JPQL or Native SQL query")
    public ResponseEntity< Map< String, Object > > execute(@Valid @RequestBody JpqlExecuteRequest request) {
        JpqlExecuteResponse result = jpqlQueryService.execute(request);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Query executed successfully",
                "data", result,
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/entities")
    @Operation(summary = "List all JPA entities and their fields")
    public ResponseEntity< Map< String, Object > > getEntities() {
        List< EntitySchemaDto > entities = jpqlQueryService.getEntitySchemas();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Entities fetched successfully",
                "data", entities,
                "timestamp", Instant.now().toString()
        ));
    }
}
