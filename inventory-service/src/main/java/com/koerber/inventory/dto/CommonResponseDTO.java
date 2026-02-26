package com.koerber.inventory.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommonResponseDTO<T> {

    private boolean success;
    private String message;
    private T data;
    private int statusCode;
}
