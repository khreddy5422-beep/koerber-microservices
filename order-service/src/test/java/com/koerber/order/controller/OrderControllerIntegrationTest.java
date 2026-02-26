package com.koerber.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.koerber.order.dto.BatchInfoDTO;
import com.koerber.order.dto.InventoryCheckResponseDTO;
import com.koerber.order.dto.InventoryUpdateResponseDTO;
import com.koerber.order.dto.OrderRequestDTO;
import com.koerber.order.service.InventoryClientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InventoryClientService inventoryClientService;

    @Test
    void placeOrder_shouldReturnCreatedOrder() throws Exception {
        InventoryCheckResponseDTO checkResponse = InventoryCheckResponseDTO.builder()
                .productId(1002L)
                .productName("Smartphone")
                .batches(List.of(
                        BatchInfoDTO.builder().batchId(9L).quantity(29).expiryDate(LocalDate.of(2026, 5, 31)).build()
                ))
                .build();

        InventoryUpdateResponseDTO updateResponse = InventoryUpdateResponseDTO.builder()
                .productId(1002L)
                .productName("Smartphone")
                .quantityDeducted(3)
                .reservedFromBatchIds(List.of(9L))
                .message("Inventory updated successfully.")
                .build();

        when(inventoryClientService.checkInventory(1002L)).thenReturn(checkResponse);
        when(inventoryClientService.updateInventory(1002L, 3)).thenReturn(updateResponse);

        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(1002L).quantity(3).build();

        mockMvc.perform(post("/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Order placed successfully."))
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.productId").value(1002))
                .andExpect(jsonPath("$.data.productName").value("Smartphone"))
                .andExpect(jsonPath("$.data.quantity").value(3))
                .andExpect(jsonPath("$.data.status").value("PLACED"))
                .andExpect(jsonPath("$.data.reservedFromBatchIds[0]").value(9))
                .andExpect(jsonPath("$.data.message").value("Order placed. Inventory reserved."));
    }

    @Test
    void placeOrder_shouldReturn404WhenProductNotFound() throws Exception {
        when(inventoryClientService.checkInventory(9999L)).thenReturn(null);

        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(9999L).quantity(1).build();

        mockMvc.perform(post("/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(404))
                .andExpect(jsonPath("$.message", containsString("Product not found")));
    }

    @Test
    void placeOrder_shouldReturn400WhenInsufficientStock() throws Exception {
        InventoryCheckResponseDTO checkResponse = InventoryCheckResponseDTO.builder()
                .productId(1001L)
                .productName("Laptop")
                .batches(List.of(
                        BatchInfoDTO.builder().batchId(1L).quantity(5).expiryDate(LocalDate.of(2026, 6, 25)).build()
                ))
                .build();

        when(inventoryClientService.checkInventory(1001L)).thenReturn(checkResponse);

        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(1001L).quantity(999).build();

        mockMvc.perform(post("/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(400))
                .andExpect(jsonPath("$.message", containsString("Insufficient stock")));
    }
}
