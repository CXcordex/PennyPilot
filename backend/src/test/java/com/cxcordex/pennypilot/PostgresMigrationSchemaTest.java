package com.cxcordex.pennypilot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:pennypilotpgtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration/postgresql",
        "app.jwt.secret=test-jwt-secret-key-at-least-32-characters-long-123456",
        "app.email.provider=none"
})
class PostgresMigrationSchemaTest {

    @Test
    void postgresqlFlywayMigrationMatchesJpaSchema() {
        // Context startup validates PostgreSQL Flyway SQL + Hibernate ddl-auto=validate
    }
}
