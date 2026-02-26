package com.koerber.inventory.controller;

import com.koerber.inventory.dto.CommonResponseDTO;
import com.koerber.inventory.dto.InventoryResponseDTO;
import com.koerber.inventory.dto.InventoryUpdateRequestDTO;
import com.koerber.inventory.dto.InventoryUpdateResponseDTO;
import com.koerber.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Inventory management endpoints")
public class InventoryController {

    private static final String INVENTORY_RETRIEVED = "Inventory retrieved successfully.";
    private static final String INVENTORY_UPDATED = "Inventory updated successfully.";

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    @Operation(summary = "Get inventory batches for a product, sorted by expiry date")
    public ResponseEntity<CommonResponseDTO<InventoryResponseDTO>> getInventory(
            @PathVariable("productId") Long productId) {

        InventoryResponseDTO data = inventoryService.getInventoryByProductId(productId);

        CommonResponseDTO<InventoryResponseDTO> response = CommonResponseDTO.<InventoryResponseDTO>builder()
                .success(true)
                .message(INVENTORY_RETRIEVED)
                .data(data)
                .statusCode(HttpStatus.OK.value())
                .build();

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/update")
    @Operation(summary = "Update inventory after an order is placed (deduct stock)")
    public ResponseEntity<CommonResponseDTO<InventoryUpdateResponseDTO>> updateInventory(
            @RequestBody InventoryUpdateRequestDTO request) {

        InventoryUpdateResponseDTO data = inventoryService.updateInventory(request);

        CommonResponseDTO<InventoryUpdateResponseDTO> response = CommonResponseDTO.<InventoryUpdateResponseDTO>builder()
                .success(true)
                .message(INVENTORY_UPDATED)
                .data(data)
                .statusCode(HttpStatus.OK.value())
                .build();

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
