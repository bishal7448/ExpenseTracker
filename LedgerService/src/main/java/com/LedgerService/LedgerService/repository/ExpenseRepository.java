package com.LedgerService.LedgerService.repository;

import com.LedgerService.LedgerService.entities.Expense;
import org.springframework.data.repository.CrudRepository;

import java.sql.Date;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends CrudRepository<Expense, Long> {

    List<Expense> findByUserId(String userId);

    List<Expense> findByUserIdAndCreatedAtBetween(String userId, Timestamp startDate, Timestamp endDate);

    Optional<Expense> findByUserIdAndExternalId(String userId, String externalId);
}
