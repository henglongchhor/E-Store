package org.example.supplier.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.supplier.entity.SupplierStatus;

@Getter
@Setter
@NoArgsConstructor
public class SupplierUpdateRequest {

    @Size(max = 150)
    private String name;

    @Size(max = 20)
    private String phone;

    @Email
    @Size(max = 150)
    private String email;

    @Size(max = 4000)
    private String address;

    private SupplierStatus status;
}
