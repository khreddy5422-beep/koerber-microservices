package com.koerber.inventory.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchResponseDTO {

    private Long batchId;
    private Integer quantity;
    private LocalDate expiryDate;
}
