
package personal_finance_manager_backend.repository;

import java.util.Date;

public interface TokenRevocationRepository {

    void revoke(String token, Date expiresAt);

    boolean isRevoked(String token);
}
