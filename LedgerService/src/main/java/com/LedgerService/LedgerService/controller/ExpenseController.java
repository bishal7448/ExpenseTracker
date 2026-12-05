package com.LedgerService.LedgerService.controller;

import com.LedgerService.LedgerService.entities.Expense;
import com.LedgerService.LedgerService.models.ExpenseDTO;
import com.LedgerService.LedgerService.services.ExpenseService;
import jakarta.websocket.server.PathParam;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;

    @GetMapping("/expense/v1/")
    public ResponseEntity<List<ExpenseDTO>> getExpenseList(@PathParam("user_id") @NonNull String userId){
        try {
            List<ExpenseDTO> expenseList = expenseService.getExpenses(userId);
            return new ResponseEntity<>(expenseList, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }
}
