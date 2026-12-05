package com.LedgerService.LedgerService.consumer;

import com.LedgerService.LedgerService.models.ExpenseDTO;
import com.LedgerService.LedgerService.services.ExpenseService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExpenseConsumer {
    public ExpenseService expenseService;

    @Autowired
    public ExpenseConsumer(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @KafkaListener(topics = "${spring.kafka.topic.name}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ExpenseDTO expenseDTO) {
        try {
            expenseService.createExpense(expenseDTO);
        } catch (Exception e) {
            System.out.println("Exception in listening the event");
        }
    }
}
