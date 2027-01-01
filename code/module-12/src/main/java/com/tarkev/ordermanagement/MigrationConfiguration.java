package com.tarkev.ordermanagement;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class MigrationConfiguration {

    @Bean
    @ConditionalOnBooleanProperty("migrations.validate-only")
    FlywayMigrationStrategy validateOnly() {
        return Flyway::validate;
    }
}
