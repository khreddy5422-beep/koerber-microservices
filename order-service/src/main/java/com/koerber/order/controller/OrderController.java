package com.koerber.order.controller;

import com.koerber.order.dto.CommonResponseDTO;
import com.koerber.order.dto.OrderRequestDTO;
import com.koerber.order.dto.OrderResponseDTO;
import com.koerber.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order management endpoints")
public class OrderController {

    private static final String ORDER_PLACED = "Order placed successfully.";

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Place a new order and reserve inventory")
    public ResponseEntity<CommonResponseDTO<OrderResponseDTO>> placeOrder(
            @RequestBody OrderRequestDTO request) {

        OrderResponseDTO data = orderService.placeOrder(request);

        CommonResponseDTO<OrderResponseDTO> response = CommonResponseDTO.<OrderResponseDTO>builder()
                .success(true)
                .message(ORDER_PLACED)
                .data(data)
                .statusCode(HttpStatus.CREATED.value())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
