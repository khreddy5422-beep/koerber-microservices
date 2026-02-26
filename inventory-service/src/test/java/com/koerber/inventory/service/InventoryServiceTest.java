package com.koerber.inventory.service;

import com.koerber.inventory.dto.InventoryResponseDTO;
import com.koerber.inventory.dto.InventoryUpdateRequestDTO;
import com.koerber.inventory.dto.InventoryUpdateResponseDTO;
import com.koerber.inventory.exception.InsufficientStockException;
import com.koerber.inventory.exception.ResourceNotFoundException;
import com.koerber.inventory.model.InventoryBatch;
import com.koerber.inventory.repository.InventoryBatchRepository;
import com.koerber.inventory.service.factory.DefaultInventoryHandler;
import com.koerber.inventory.service.factory.InventoryHandlerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryBatchRepository repository;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        DefaultInventoryHandler handler = new DefaultInventoryHandler(repository);
        InventoryHandlerFactory factory = new InventoryHandlerFactory(List.of(handler));
        inventoryService = new InventoryService(factory);
    }

    @Test
    void getInventoryByProductId_shouldReturnBatchesSortedByExpiry() {
        Long productId = 1001L;
        List<InventoryBatch> batches = List.of(
                InventoryBatch.builder().batchId(1L).productId(productId)
                        .productName("Laptop").quantity(50).expiryDate(LocalDate.of(2026, 6, 25)).build(),
                InventoryBatch.builder().batchId(2L).productId(productId)
                        .productName("Laptop").quantity(30).expiryDate(LocalDate.of(2026, 12, 31)).build()
        );
        when(repository.findByProductIdOrderByExpiryDateAsc(productId)).thenReturn(batches);

        InventoryResponseDTO response = inventoryService.getInventoryByProductId(productId);

        assertNotNull(response);
        assertEquals(productId, response.getProductId());
        assertEquals("Laptop", response.getProductName());
        assertEquals(2, response.getBatches().size());
        assertTrue(response.getBatches().get(0).getExpiryDate()
                .isBefore(response.getBatches().get(1).getExpiryDate()));
    }

    @Test
    void getInventoryByProductId_shouldThrowResourceNotFoundWhenNoProduct() {
        when(repository.findByProductIdOrderByExpiryDateAsc(9999L)).thenReturn(Collections.emptyList());

        assertThrows(ResourceNotFoundException.class,
                () -> inventoryService.getInventoryByProductId(9999L));
    }

    @Test
    void updateInventory_shouldDeductFromEarliestExpiryFirst() {
        Long productId = 1002L;
        InventoryBatch batch1 = InventoryBatch.builder().batchId(9L).productId(productId)
                .productName("Smartphone").quantity(29).expiryDate(LocalDate.of(2026, 5, 31)).build();
        InventoryBatch batch2 = InventoryBatch.builder().batchId(10L).productId(productId)
                .productName("Smartphone").quantity(83).expiryDate(LocalDate.of(2026, 11, 15)).build();

        when(repository.findByProductIdAndQuantityGreaterThanOrderByExpiryDateAsc(productId, 0))
                .thenReturn(List.of(batch1, batch2));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(productId).quantity(3).build();

        InventoryUpdateResponseDTO response = inventoryService.updateInventory(request);

        assertNotNull(response);
        assertEquals(productId, response.getProductId());
        assertEquals(3, response.getQuantityDeducted());
        assertEquals(List.of(9L), response.getReservedFromBatchIds());
        assertEquals(26, batch1.getQuantity());
    }

    @Test
    void updateInventory_shouldDeductAcrossMultipleBatches() {
        Long productId = 1002L;
        InventoryBatch batch1 = InventoryBatch.builder().batchId(9L).productId(productId)
                .productName("Smartphone").quantity(5).expiryDate(LocalDate.of(2026, 5, 31)).build();
        InventoryBatch batch2 = InventoryBatch.builder().batchId(10L).productId(productId)
                .productName("Smartphone").quantity(83).expiryDate(LocalDate.of(2026, 11, 15)).build();

        when(repository.findByProductIdAndQuantityGreaterThanOrderByExpiryDateAsc(productId, 0))
                .thenReturn(List.of(batch1, batch2));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(productId).quantity(10).build();

        InventoryUpdateResponseDTO response = inventoryService.updateInventory(request);

        assertEquals(List.of(9L, 10L), response.getReservedFromBatchIds());
        assertEquals(0, batch1.getQuantity());
        assertEquals(78, batch2.getQuantity());
    }

    @Test
    void updateInventory_shouldThrowInsufficientStockException() {
        Long productId = 1001L;
        InventoryBatch batch = InventoryBatch.builder().batchId(1L).productId(productId)
                .productName("Laptop").quantity(5).expiryDate(LocalDate.of(2026, 6, 25)).build();

        when(repository.findByProductIdAndQuantityGreaterThanOrderByExpiryDateAsc(productId, 0))
                .thenReturn(List.of(batch));

        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(productId).quantity(100).build();

        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> inventoryService.updateInventory(request));
        assertTrue(ex.getMessage().contains("Insufficient stock"));
    }

    @Test
    void updateInventory_shouldThrowResourceNotFoundWhenNoInventory() {
        when(repository.findByProductIdAndQuantityGreaterThanOrderByExpiryDateAsc(9999L, 0))
                .thenReturn(Collections.emptyList());

        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(9999L).quantity(5).build();

        assertThrows(ResourceNotFoundException.class,
                () -> inventoryService.updateInventory(request));
    }
}
