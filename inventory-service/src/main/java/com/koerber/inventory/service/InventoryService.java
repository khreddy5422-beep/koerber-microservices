package com.koerber.inventory.service;

import com.koerber.inventory.dto.InventoryResponseDTO;
import com.koerber.inventory.dto.InventoryUpdateRequestDTO;
import com.koerber.inventory.dto.InventoryUpdateResponseDTO;
import com.koerber.inventory.service.factory.InventoryHandler;
import com.koerber.inventory.service.factory.InventoryHandlerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryHandlerFactory handlerFactory;

    /**
     * Retrieves inventory for a product using the default handler.
     */
    public InventoryResponseDTO getInventoryByProductId(Long productId) {
        InventoryHandler handler = handlerFactory.getDefaultHandler();
        return handler.getInventory(productId);
    }

    /**
     * Updates (deducts) inventory after an order is placed.
     */
    @Transactional
    public InventoryUpdateResponseDTO updateInventory(InventoryUpdateRequestDTO request) {
        InventoryHandler handler = handlerFactory.getDefaultHandler();
        return handler.deductStock(request.getProductId(), request.getQuantity());
    }
}
