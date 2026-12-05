package com.LedgerService.LedgerService.services;

import com.LedgerService.LedgerService.entities.Expense;
import com.LedgerService.LedgerService.models.ExpenseDTO;
import com.LedgerService.LedgerService.repository.ExpenseRepository;
import lombok.AllArgsConstructor;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@AllArgsConstructor
public class ExpenseService {
    @Autowired
    private ExpenseRepository expenseRepository;

    private ObjectMapper objectMapper = new ObjectMapper();

//    @Autowired
//    public ExpenseService(ExpenseRepository expenseRepository) {
//        this.expenseRepository = expenseRepository;
//    }

    public boolean createExpense(ExpenseDTO expenseDTO) {
        setCurrency(expenseDTO);
        try {
            expenseRepository.save(objectMapper.convertValue(expenseDTO, Expense.class));
            return true;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    public boolean updateExpense(ExpenseDTO expenseDTO) {
        Optional<Expense> expense = expenseRepository.findByUserIdAndExternalId(
                expenseDTO.getUserId(),
                expenseDTO.getExternalId()
        );

        if (expense.isPresent()) {
            Expense updatedExpense = expense.get();
            updatedExpense.setCurrency(Strings.isNotBlank(expenseDTO.getCurrency()) ? expenseDTO.getCurrency() : updatedExpense.getCurrency());
            updatedExpense.setMerchant(Strings.isNotBlank(expenseDTO.getMerchant()) ? expenseDTO.getMerchant() : updatedExpense.getMerchant());
            updatedExpense.setAmount(expenseDTO.getAmount());
            expenseRepository.save(updatedExpense);
            return true;
        } else {
            return false;
        }
    }

    public List<ExpenseDTO> getExpenses(String userId) {
        List<Expense> expenseList = expenseRepository.findByUserId(userId);
        return objectMapper.convertValue(expenseList, new TypeReference<List<ExpenseDTO>>() {
        });
    }

    private void setCurrency(ExpenseDTO expenseDTO) {
        if(Objects.isNull(expenseDTO.getCurrency())) {
            expenseDTO.setCurrency("INR");
        }
    }
}
