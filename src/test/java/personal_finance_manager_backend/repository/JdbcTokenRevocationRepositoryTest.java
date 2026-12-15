
package personal_finance_manager_backend.repository;

import java.sql.Timestamp;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class JdbcTokenRevocationRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private JdbcTokenRevocationRepository repository;

    @Test
    void revokeStoresHashedToken() {
        String token = "sample.jwt.token";
        Date expiresAt = new Date();

        repository.revoke(token, expiresAt);

        verify(jdbcTemplate).update(
                anyString(),
                anyString(),
                any(Timestamp.class)
        );
    }

    @Test
    void isRevokedReturnsTrueWhenTokenExists() {
        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                anyString()
        )).thenReturn(1);

        boolean result = repository.isRevoked("sample.jwt.token");

        assertTrue(result);
    }

    @Test
    void isRevokedReturnsFalseWhenTokenDoesNotExist() {
        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                anyString()
        )).thenReturn(0);

        boolean result = repository.isRevoked("sample.jwt.token");

        assertFalse(result);
    }

    @Test
    void isRevokedReturnsFalseWhenCountIsNull() {
        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                anyString()
        )).thenReturn(null);

        boolean result = repository.isRevoked("sample.jwt.token");

        assertFalse(result);
    }
}
