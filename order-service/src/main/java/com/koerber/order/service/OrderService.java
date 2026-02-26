package com.koerber.order.service;

import com.koerber.order.dto.BatchInfoDTO;
import com.koerber.order.dto.InventoryCheckResponseDTO;
import com.koerber.order.dto.InventoryUpdateResponseDTO;
import com.koerber.order.dto.OrderRequestDTO;
import com.koerber.order.dto.OrderResponseDTO;
import com.koerber.order.exception.InsufficientStockException;
import com.koerber.order.exception.ResourceNotFoundException;
import com.koerber.order.model.Order;
import com.koerber.order.model.OrderStatus;
import com.koerber.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryClientService inventoryClientService;

    /**
     * Places a new order:
     * 1. Checks inventory availability via Inventory Service
     * 2. Validates sufficient stock
        * 3. Deducts stock via Inventory Service
     * 4. Persists the order
     */
    @Transactional
    public OrderResponseDTO placeOrder(OrderRequestDTO request) {
        log.info("Placing order for product: {}, quantity: {}", request.getProductId(), request.getQuantity());

        // Step 1: Check inventory availability
      InventoryCheckResponseDTO inventory = inventoryClientService.checkInventory(request.getProductId());

        if (inventory == null || inventory.getBatches() == null || inventory.getBatches().isEmpty()) {
            throw new ResourceNotFoundException(
                    "Product not found or no inventory available for product: " + request.getProductId());
        }

        // Step 2: Calculate total available stock
        int totalAvailable = inventory.getBatches().stream()
                .mapToInt(BatchInfoDTO::getQuantity)
                .sum();

        if (totalAvailable < request.getQuantity()) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + request.getProductId()
                            + ". Available: " + totalAvailable + ", Requested: " + request.getQuantity());
        }

        // Step 3: Update inventory (deduct stock)
        InventoryUpdateResponseDTO updateResponse = inventoryClientService
                .updateInventory(request.getProductId(), request.getQuantity());

        // Step 4: Save order
        Order order = Order.builder()
                .productId(request.getProductId())
                .productName(updateResponse.getProductName())
                .quantity(request.getQuantity())
                .status(OrderStatus.PLACED)
                .orderDate(LocalDate.now())
                .build();

        Order savedOrder = orderRepository.save(order);

        return OrderResponseDTO.builder()
                .orderId(savedOrder.getOrderId())
                .productId(savedOrder.getProductId())
                .productName(savedOrder.getProductName())
                .quantity(savedOrder.getQuantity())
                .status(savedOrder.getStatus().name())
                .reservedFromBatchIds(updateResponse.getReservedFromBatchIds())
                .message("Order placed. Inventory reserved.")
                .build();
    }
}
