package com.smartcampus.service;

import com.smartcampus.dto.HealthResponse;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;

/**
 * Verifie la disponibilite du backend et la connectivite a la base de donnees.
 */
@Service
public class HealthService {

    private static final String SERVICE_NAME = "smartcampus-backend";
    private final DataSource dataSource;

    public HealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public HealthResponse checkHealth() {
        boolean dbUp = isDatabaseReachable();
        String status = dbUp ? "UP" : "DEGRADED";
        String databaseStatus = dbUp ? "UP" : "DOWN";
        return new HealthResponse(status, SERVICE_NAME, databaseStatus, Instant.now());
    }

    private boolean isDatabaseReachable() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (SQLException ex) {
            return false;
        }
    }
}
