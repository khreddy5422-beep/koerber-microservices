package com.koerber.inventory.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryUpdateRequestDTO {

    private Long productId;
    private Integer quantity;
}
