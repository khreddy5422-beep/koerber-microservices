package com.koerber.inventory.service.factory;

import com.koerber.inventory.dto.InventoryResponseDTO;
import com.koerber.inventory.dto.InventoryUpdateResponseDTO;

/**
 * Strategy interface for handling inventory operations.
 * Implement this interface to add new inventory handling logic
 * (e.g., perishable goods, hazardous materials, etc.)
 */
public interface InventoryHandler {

    /**
     * Returns the type of inventory this handler manages.
     */
    String getType();

    /**
     * Retrieves inventory batches for a given product, sorted by expiry date.
     */
    InventoryResponseDTO getInventory(Long productId);

    /**
     * Deducts stock from inventory batches using the appropriate strategy.
     * Default strategy: FEFO (First Expiry, First Out).
     */
    InventoryUpdateResponseDTO deductStock(Long productId, Integer quantity);
}
