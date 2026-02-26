package com.koerber.inventory.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryResponseDTO {

    private Long productId;
    private String productName;
    private List<BatchResponseDTO> batches;
}
