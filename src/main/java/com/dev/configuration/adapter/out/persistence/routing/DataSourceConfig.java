package com.dev.configuration.adapter.out.persistence.routing;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.flyway.autoconfigure.FlywayDataSource;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DataSourceConfig {

    @Bean
    @ConfigurationProperties("app.datasource.write")
    public DataSourceProperties writeDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @ConfigurationProperties("app.datasource.read")
    public DataSourceProperties readDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @FlywayDataSource
    @ConfigurationProperties("app.datasource.write.hikari")
    public HikariDataSource writeDataSource(
            @Qualifier("writeDataSourceProperties") DataSourceProperties writeDataSourceProperties
    ) {
        return writeDataSourceProperties
                .initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean
    @ConfigurationProperties("app.datasource.read.hikari")
    public HikariDataSource readDataSource(
            @Qualifier("readDataSourceProperties") DataSourceProperties readDataSourceProperties
    ) {
        return readDataSourceProperties
                .initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean
    @Primary
    public DataSource dataSource(
            @Qualifier("writeDataSource") DataSource writeDataSource,
            @Qualifier("readDataSource") DataSource readDataSource
    ) {
        ClientDataSourceRouter router = new ClientDataSourceRouter();
        Map<Object, Object> targets = new HashMap<>();
        targets.put(DatabaseConnection.WRITE, writeDataSource);
        targets.put(DatabaseConnection.READ, readDataSource);
        router.setTargetDataSources(targets);
        router.setDefaultTargetDataSource(writeDataSource);
        return router;
    }
}
