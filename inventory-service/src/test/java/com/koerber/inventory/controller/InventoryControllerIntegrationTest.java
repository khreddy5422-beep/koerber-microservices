package com.koerber.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.koerber.inventory.dto.InventoryUpdateRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InventoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getInventory_shouldReturnBatchesSortedByExpiry() throws Exception {
        mockMvc.perform(get("/inventory/1005"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Inventory retrieved successfully."))
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.data.productId").value(1005))
                .andExpect(jsonPath("$.data.productName").value("Smartwatch"))
                .andExpect(jsonPath("$.data.batches", hasSize(3)))
                .andExpect(jsonPath("$.data.batches[0].expiryDate").value("2026-03-31"))
                .andExpect(jsonPath("$.data.batches[1].expiryDate").value("2026-04-24"))
                .andExpect(jsonPath("$.data.batches[2].expiryDate").value("2026-05-30"));
    }

    @Test
    void getInventory_shouldReturn404ForNonExistentProduct() throws Exception {
        mockMvc.perform(get("/inventory/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(404))
                .andExpect(jsonPath("$.message", containsString("No inventory found")));
    }

    @Test
    void updateInventory_shouldDeductStockSuccessfully() throws Exception {
        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(1001L).quantity(5).build();

        mockMvc.perform(post("/inventory/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.data.productId").value(1001))
                .andExpect(jsonPath("$.data.productName").value("Laptop"))
                .andExpect(jsonPath("$.data.quantityDeducted").value(5))
                .andExpect(jsonPath("$.data.reservedFromBatchIds").isNotEmpty());
    }

    @Test
    void updateInventory_shouldReturn400ForInsufficientStock() throws Exception {
        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(1001L).quantity(99999).build();

        mockMvc.perform(post("/inventory/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(400))
                .andExpect(jsonPath("$.message", containsString("Insufficient stock")));
    }
}
