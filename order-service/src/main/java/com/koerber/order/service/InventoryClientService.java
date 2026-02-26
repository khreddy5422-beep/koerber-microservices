package com.koerber.order.service;

import com.koerber.order.dto.CommonResponseDTO;
import com.koerber.order.dto.InventoryCheckResponseDTO;
import com.koerber.order.dto.InventoryUpdateRequestDTO;
import com.koerber.order.dto.InventoryUpdateResponseDTO;
import com.koerber.order.exception.ResourceNotFoundException;
import com.koerber.order.exception.ServiceUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Client for communicating with the Inventory Service via REST API.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryClientService {

    private final WebClient inventoryWebClient;

    /**
     * Checks inventory availability for a given product.
     */
    public InventoryCheckResponseDTO checkInventory(Long productId) {
        log.info("Checking inventory for product: {}", productId);

        CommonResponseDTO<InventoryCheckResponseDTO> responseWrapper = inventoryWebClient.get()
                .uri("/inventory/{productId}", productId)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response ->
                        Mono.error(new ResourceNotFoundException("Product not found: " + productId)))
                .onStatus(HttpStatusCode::is5xxServerError, response ->
                        Mono.error(new ServiceUnavailableException("Inventory service is unavailable.")))
                .bodyToMono(new ParameterizedTypeReference<CommonResponseDTO<InventoryCheckResponseDTO>>() {})
                .block();

        return responseWrapper != null ? responseWrapper.getData() : null;
    }

    /**
     * Updates inventory (deducts stock) after an order is placed.
     */
    public InventoryUpdateResponseDTO updateInventory(Long productId, Integer quantity) {
        log.info("Updating inventory for product: {}, quantity: {}", productId, quantity);

        InventoryUpdateRequestDTO request = InventoryUpdateRequestDTO.builder()
                .productId(productId)
                .quantity(quantity)
                .build();

        CommonResponseDTO<InventoryUpdateResponseDTO> responseWrapper = inventoryWebClient.post()
                .uri("/inventory/update")
                .bodyValue(request)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response ->
                        response.bodyToMono(String.class)
                                .flatMap(body -> Mono.error(new IllegalArgumentException(
                                        "Failed to update inventory: " + body))))
                .onStatus(HttpStatusCode::is5xxServerError, response ->
                        Mono.error(new ServiceUnavailableException("Inventory service is unavailable.")))
                .bodyToMono(new ParameterizedTypeReference<CommonResponseDTO<InventoryUpdateResponseDTO>>() {})
                .block();

        return responseWrapper != null ? responseWrapper.getData() : null;
    }
}