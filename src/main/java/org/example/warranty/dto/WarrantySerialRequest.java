package org.example.warranty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class WarrantySerialRequest {
    @NotBlank @Size(max = 150)
    private String serialNumber;
}
