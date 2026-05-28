package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.Accounts;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountsRepository extends JpaRepository<Accounts, Long> {

    boolean existsByUsername(String username);

    Optional<Accounts> findByUsername(String username);
}
