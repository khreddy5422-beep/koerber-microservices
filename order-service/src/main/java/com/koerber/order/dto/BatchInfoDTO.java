package com.koerber.order.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchInfoDTO {

    private Long batchId;
    private Integer quantity;
    private LocalDate expiryDate;
}
