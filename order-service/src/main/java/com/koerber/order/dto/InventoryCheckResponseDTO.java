package com.koerber.order.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryCheckResponseDTO {

    private Long productId;
    private String productName;
    private List<BatchInfoDTO> batches;
}
