package com.smartcampus.service;

import com.smartcampus.controller.HealthController;
import com.smartcampus.dto.HealthResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthServiceTest {

    @Mock
    private DataSource dataSource;

    @Mock
    private Connection connection;

    @Test
    void checkHealthReturnsUpWhenConnectionIsValid() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);

        HealthService healthService = new HealthService(dataSource);
        HealthController controller = new HealthController(healthService);

        ResponseEntity<HealthResponse> response = controller.health();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("UP");
        assertThat(response.getBody().database()).isEqualTo("UP");
    }

    @Test
    void checkHealthReturnsDegradedWhenSqlExceptionOccurs() throws SQLException {
        when(dataSource.getConnection()).thenThrow(new SQLException("DB unreachable"));

        HealthService healthService = new HealthService(dataSource);
        HealthController controller = new HealthController(healthService);

        ResponseEntity<HealthResponse> response = controller.health();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("DEGRADED");
        assertThat(response.getBody().database()).isEqualTo("DOWN");
    }

    @Test
    void checkHealthReturnsDegradedWhenConnectionIsInvalid() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(false);

        HealthService healthService = new HealthService(dataSource);
        HealthResponse response = healthService.checkHealth();

        assertThat(response.status()).isEqualTo("DEGRADED");
        assertThat(response.database()).isEqualTo("DOWN");
    }
}
