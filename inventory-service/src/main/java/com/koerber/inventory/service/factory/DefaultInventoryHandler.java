package com.koerber.inventory.service.factory;

import com.koerber.inventory.dto.BatchResponseDTO;
import com.koerber.inventory.dto.InventoryResponseDTO;
import com.koerber.inventory.dto.InventoryUpdateResponseDTO;
import com.koerber.inventory.exception.InsufficientStockException;
import com.koerber.inventory.exception.ResourceNotFoundException;
import com.koerber.inventory.model.InventoryBatch;
import com.koerber.inventory.repository.InventoryBatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Default inventory handler that uses FEFO (First Expiry, First Out) strategy.
 * Stock is deducted from batches with the earliest expiry date first.
 */
@Component
@RequiredArgsConstructor
public class DefaultInventoryHandler implements InventoryHandler {

    private final InventoryBatchRepository repository;

    @Override
    public String getType() {
        return "DEFAULT";
    }

    @Override
    public InventoryResponseDTO getInventory(Long productId) {
        List<InventoryBatch> batches = repository.findByProductIdOrderByExpiryDateAsc(productId);

        if (batches.isEmpty()) {
            throw new ResourceNotFoundException("No inventory found for product: " + productId);
        }

        List<BatchResponseDTO> batchResponses = batches.stream()
                .map(batch -> BatchResponseDTO.builder()
                        .batchId(batch.getBatchId())
                        .quantity(batch.getQuantity())
                        .expiryDate(batch.getExpiryDate())
                        .build())
                .toList();

        return InventoryResponseDTO.builder()
                .productId(productId)
                .productName(batches.get(0).getProductName())
                .batches(batchResponses)
                .build();
    }

    @Override
    public InventoryUpdateResponseDTO deductStock(Long productId, Integer quantity) {
        List<InventoryBatch> batches = repository
                .findByProductIdAndQuantityGreaterThanOrderByExpiryDateAsc(productId, 0);

        if (batches.isEmpty()) {
            throw new ResourceNotFoundException("No inventory found for product: " + productId);
        }

        int totalAvailable = batches.stream().mapToInt(InventoryBatch::getQuantity).sum();
        if (totalAvailable < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + productId
                            + ". Available: " + totalAvailable + ", Requested: " + quantity);
        }

        int remaining = quantity;
        List<Long> reservedBatchIds = new ArrayList<>();

        for (InventoryBatch batch : batches) {
            if (remaining <= 0) break;

            int deduction = Math.min(batch.getQuantity(), remaining);
            batch.setQuantity(batch.getQuantity() - deduction);
            repository.save(batch);

            reservedBatchIds.add(batch.getBatchId());
            remaining -= deduction;
        }

        return InventoryUpdateResponseDTO.builder()
                .productId(productId)
                .productName(batches.get(0).getProductName())
                .quantityDeducted(quantity)
                .reservedFromBatchIds(reservedBatchIds)
                .message("Inventory updated successfully.")
                .build();
    }
}
