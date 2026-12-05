package com.LedgerService.LedgerService.deserializer;

import com.LedgerService.LedgerService.models.ExpenseDTO;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.serialization.Deserializer;
import tools.jackson.databind.ObjectMapper;

import java.nio.ByteBuffer;
import java.util.Map;

public class ExpenseDeserializer implements Deserializer<ExpenseDTO> {

    @Override
    public ExpenseDTO deserialize(String arg, byte[] data) {
        ObjectMapper objectMapper = new ObjectMapper();

        ExpenseDTO expenseDTO = null;
        try {
            expenseDTO = objectMapper.readValue(data, ExpenseDTO.class);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return expenseDTO;
    }

    @Override
    public void configure(Map<String, ?> configs, boolean isKey) {
        Deserializer.super.configure(configs, isKey);
    }

    @Override
    public ExpenseDTO deserialize(String topic, Headers headers, byte[] data) {
        return Deserializer.super.deserialize(topic, headers, data);
    }

    @Override
    public ExpenseDTO deserialize(String topic, Headers headers, ByteBuffer data) {
        return Deserializer.super.deserialize(topic, headers, data);
    }

    @Override
    public void close() {
        Deserializer.super.close();
    }
}
