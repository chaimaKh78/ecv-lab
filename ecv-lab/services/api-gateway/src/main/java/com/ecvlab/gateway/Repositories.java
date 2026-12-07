package com.ecvlab.gateway;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
    boolean existsByUsername(String username);
}

interface AuthTokenRepository extends JpaRepository<AuthToken, String> {
}
