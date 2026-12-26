package com.sms.admin.jpql.service;

import com.sms.admin.jpql.dto.EntitySchemaDto;
import com.sms.admin.jpql.dto.JpqlExecuteRequest;
import com.sms.admin.jpql.dto.JpqlExecuteResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.EntityType;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class JpqlQueryService {

    private static final Set< String > RESULT_SET_TYPES = Set.of("SELECT", "WITH", "SHOW", "EXPLAIN", "DESCRIBE");

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public JpqlExecuteResponse execute(JpqlExecuteRequest request) {
        long startTime = System.currentTimeMillis();
        String rawQuery = request.jpql().trim();
        String queryType = detectQueryType(rawQuery);
        String adminUser = getCurrentAdmin();

        Query query = request.nativeSql()
                ? entityManager.createNativeQuery(rawQuery)
                : entityManager.createQuery(rawQuery);

        if (RESULT_SET_TYPES.contains(queryType)) {
            if (request.maxResults() != null && request.maxResults() > 0) {
                query.setMaxResults(request.maxResults());
            }

            List< ? > rawResults = query.getResultList();
            List< Map< String, Object > > rows = new ArrayList< >();
            LinkedHashSet< String > columns = new LinkedHashSet< >();

            for (Object item : rawResults) {
                Map< String, Object > row = convertToRowMap(item);
                columns.addAll(row.keySet());
                rows.add(row);
            }

            long elapsed = System.currentTimeMillis() - startTime;
            log.info("[JPQL Console] admin={} native={} type={} rows={} timeMs={} query={}",
                    adminUser, request.nativeSql(), queryType, rows.size(), elapsed, rawQuery);

            return new JpqlExecuteResponse(
                    queryType,
                    new ArrayList< >(columns),
                    rows,
                    rows.size(),
                    null,
                    elapsed
            );
        } else {
            int affected = query.executeUpdate();
            long elapsed = System.currentTimeMillis() - startTime;

            log.info("[JPQL Console] admin={} native={} type={} affected={} timeMs={} query={}",
                    adminUser, request.nativeSql(), queryType, affected, elapsed, rawQuery);

            return new JpqlExecuteResponse(
                    queryType,
                    List.of(),
                    List.of(),
                    0,
                    affected,
                    elapsed
            );
        }
    }

    @Transactional(readOnly = true)
    public List< EntitySchemaDto > getEntitySchemas() {
        return entityManager.getMetamodel().getEntities().stream()
                .sorted(Comparator.comparing(EntityType::getName))
                .map(entity -> {
                    List< String > fields = entity.getAttributes().stream()
                            .map(Attribute::getName)
                            .sorted()
                            .toList();
                    return new EntitySchemaDto(entity.getName(), fields);
                })
                .toList();
    }

    private String detectQueryType(String rawQuery) {
        String firstToken = rawQuery.split("\\s+", 2)[0].toUpperCase(Locale.ROOT);
        return switch (firstToken) {
            case "SELECT", "WITH", "SHOW", "EXPLAIN", "DESCRIBE",
                 "UPDATE", "DELETE", "INSERT", "CREATE", "ALTER", "DROP", "TRUNCATE" -> firstToken;
            default -> "OTHER";
        };
    }

    private Map< String, Object > convertToRowMap(Object item) {
        Map< String, Object > map = new LinkedHashMap< >();

        if (item == null) {
            map.put("result", null);
            return map;
        }

        if (item instanceof Object[] arr) {
            for (int i = 0; i < arr.length; i++) {
                map.put("col_" + (i + 1), safeValue(arr[i]));
            }
            return map;
        }

        if (item instanceof Map< ?, ? > m) {
            m.forEach((k, v) -> map.put(String.valueOf(k), safeValue(v)));
            return map;
        }

        if (isSimpleType(item)) {
            map.put("result", item);
            return map;
        }

        // JPA Entity -> flat field map (avoids lazy-loading / circular JSON issues)
        Object unproxied = Hibernate.unproxy(item);
        Class< ? > clazz = unproxied.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object val = field.get(unproxied);
                    map.putIfAbsent(field.getName(), safeValue(val));
                } catch (Exception e) {
                    map.putIfAbsent(field.getName(), "[unreadable]");
                }
            }
            clazz = clazz.getSuperclass();
        }
        return map;
    }

    private Object safeValue(Object val) {
        if (val == null || isSimpleType(val)) {
            return val;
        }
        if (!Hibernate.isInitialized(val)) {
            return "[Lazy Proxy]";
        }
        if (val instanceof Collection< ? > col) {
            return "[Collection size=" + col.size() + "]";
        }
        return val.toString();
    }

    private boolean isSimpleType(Object val) {
        return val instanceof CharSequence
                || val instanceof Number
                || val instanceof Boolean
                || val instanceof UUID
                || val instanceof Enum< ? >
                || val instanceof Temporal
                || val instanceof Date;
    }

    private String getCurrentAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "unknown";
    }
}
