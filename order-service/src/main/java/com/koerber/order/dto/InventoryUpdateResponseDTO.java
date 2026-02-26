package com.koerber.order.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryUpdateResponseDTO {

    private Long productId;
    private String productName;
    private Integer quantityDeducted;
    private List<Long> reservedFromBatchIds;
    private String message;
}
