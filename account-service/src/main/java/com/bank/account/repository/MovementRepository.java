package com.bank.account.repository;

import com.bank.account.entity.Movement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovementRepository extends JpaRepository<Movement, String> {
}
