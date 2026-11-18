package ru.vsu.cs.config;

import org.flywaydb.core.Flyway;

public final class DatabaseMigrator {
    private DatabaseMigrator() {
    }

    public static void migrate(DatabaseConfig config) {
        Flyway.configure()
                .dataSource(config.url(), config.user(), config.password())
                // существующая схема проекта уже соответствует первой миграции
                .baselineOnMigrate(true)
                .load()
                .migrate();
    }
}
