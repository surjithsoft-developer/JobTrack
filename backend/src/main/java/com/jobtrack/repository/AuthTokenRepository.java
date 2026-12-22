
package com.jobtrack.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.AuthToken;

@Repository
public interface AuthTokenRepository
        extends JpaRepository<AuthToken, Long> {

    // Find token using its hash
    Optional<AuthToken> findByTokenHash(String tokenHash);

    // Get all tokens belonging to a user
    List<AuthToken> findByUserId(Long userId);

    // Get active tokens of a user
    List<AuthToken> findByUserIdAndRevokedAtIsNull(Long userId);

    // Find tokens by type
    List<AuthToken> findByTokenType(String tokenType);
}
