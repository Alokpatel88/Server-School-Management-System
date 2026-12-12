package com.sms.shared.tenant;

import com.sms.TestcontainersConfig;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfig.class)
class TenantIsolationIT {

    @Autowired
    private TenantSchemaManager schemaManager;

    @Autowired
    private SchemaMultiTenantConnectionProvider connectionProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void dataWrittenInTenantAIsInvisibleInTenantB() {
        schemaManager.createAndMigrateTenant("school_a");
        schemaManager.createAndMigrateTenant("school_b");

        jdbcTemplate.update(
                "INSERT INTO tenant_school_a.students (admission_no, first_name, class_id) VALUES ('ADM-001', 'Aarav', '10')"
        );

        Integer countInA = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tenant_school_a.students", Integer.class);
        Integer countInB = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tenant_school_b.students", Integer.class);

        assertThat(countInA).isEqualTo(1);
        assertThat(countInB).isZero();
    }

    @Test
    void connectionResetsSearchPathToPublicEvenAfterException() throws Exception {
        schemaManager.createAndMigrateTenant("school_c");
        Connection conn = connectionProvider.getConnection("tenant_school_c");

        try (Statement stmt = conn.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SHOW search_path")) {
                rs.next();
                assertThat(rs.getString(1)).contains("tenant_school_c");
            }
            // Simulate a query failure inside tenant schema
            assertThatThrownBy(() -> stmt.executeQuery("SELECT * FROM non_existent_table"))
                    .isInstanceOf(Exception.class);
        } finally {
            connectionProvider.releaseConnection("tenant_school_c", conn);
        }

        try (Connection nextConn = connectionProvider.getAnyConnection();
             Statement stmt = nextConn.createStatement();
             ResultSet rs = stmt.executeQuery("SHOW search_path")) {
            rs.next();
            assertThat(rs.getString(1)).doesNotContain("tenant_school_c");
        }
    }

    @Test
    void rejectsSqlInjectionSchoolCode() {
        assertThatThrownBy(() -> TenantContext.toSchemaName("school_a; DROP TABLE users;--"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
