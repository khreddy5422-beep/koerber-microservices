package com.koerber.order.service;

import com.koerber.order.dto.BatchInfoDTO;
import com.koerber.order.dto.InventoryCheckResponseDTO;
import com.koerber.order.dto.InventoryUpdateResponseDTO;
import com.koerber.order.dto.OrderRequestDTO;
import com.koerber.order.dto.OrderResponseDTO;
import com.koerber.order.exception.InsufficientStockException;
import com.koerber.order.exception.ResourceNotFoundException;
import com.koerber.order.model.Order;
import com.koerber.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private InventoryClientService inventoryClientService;

    @InjectMocks
    private OrderService orderService;

    @Test
    void placeOrder_shouldSuccessfullyPlaceOrder() {
        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(1002L).quantity(3).build();

        InventoryCheckResponseDTO inventoryCheck = InventoryCheckResponseDTO.builder()
                .productId(1002L)
                .productName("Smartphone")
                .batches(List.of(
                        BatchInfoDTO.builder().batchId(9L).quantity(29).expiryDate(LocalDate.of(2026, 5, 31)).build(),
                        BatchInfoDTO.builder().batchId(10L).quantity(83).expiryDate(LocalDate.of(2026, 11, 15)).build()
                ))
                .build();

        InventoryUpdateResponseDTO updateResponse = InventoryUpdateResponseDTO.builder()
                .productId(1002L)
                .productName("Smartphone")
                .quantityDeducted(3)
                .reservedFromBatchIds(List.of(9L))
                .message("Inventory updated successfully.")
                .build();

        when(inventoryClientService.checkInventory(1002L)).thenReturn(inventoryCheck);
        when(inventoryClientService.updateInventory(1002L, 3)).thenReturn(updateResponse);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setOrderId(11L);
            return order;
        });

        OrderResponseDTO response = orderService.placeOrder(request);

        assertNotNull(response);
        assertEquals(11L, response.getOrderId());
        assertEquals(1002L, response.getProductId());
        assertEquals("Smartphone", response.getProductName());
        assertEquals(3, response.getQuantity());
        assertEquals("PLACED", response.getStatus());
        assertEquals(List.of(9L), response.getReservedFromBatchIds());
        assertEquals("Order placed. Inventory reserved.", response.getMessage());

        verify(inventoryClientService).checkInventory(1002L);
        verify(inventoryClientService).updateInventory(1002L, 3);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void placeOrder_shouldThrowResourceNotFoundWhenProductNotFound() {
        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(9999L).quantity(1).build();

        when(inventoryClientService.checkInventory(9999L)).thenReturn(null);

        assertThrows(ResourceNotFoundException.class, () -> orderService.placeOrder(request));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void placeOrder_shouldThrowInsufficientStockException() {
        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(1001L).quantity(999).build();

        InventoryCheckResponseDTO inventoryCheck = InventoryCheckResponseDTO.builder()
                .productId(1001L)
                .productName("Laptop")
                .batches(List.of(
                        BatchInfoDTO.builder().batchId(1L).quantity(68).expiryDate(LocalDate.of(2026, 6, 25)).build()
                ))
                .build();

        when(inventoryClientService.checkInventory(1001L)).thenReturn(inventoryCheck);

        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> orderService.placeOrder(request));
        assertTrue(ex.getMessage().contains("Insufficient stock"));
        verify(inventoryClientService, never()).updateInventory(anyLong(), anyInt());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void placeOrder_shouldThrowResourceNotFoundWhenNoBatches() {
        OrderRequestDTO request = OrderRequestDTO.builder()
                .productId(1001L).quantity(1).build();

        InventoryCheckResponseDTO inventoryCheck = InventoryCheckResponseDTO.builder()
                .productId(1001L)
                .productName("Laptop")
                .batches(List.of())
                .build();

        when(inventoryClientService.checkInventory(1001L)).thenReturn(inventoryCheck);

        assertThrows(ResourceNotFoundException.class, () -> orderService.placeOrder(request));
    }
}
