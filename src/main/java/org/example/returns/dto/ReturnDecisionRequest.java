package org.example.returns.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ReturnDecisionRequest {
    @Size(max = 500)
    private String note;
}
