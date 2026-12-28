package org.example.supplier.service;

import org.example.common.exception.BadRequestException;
import org.example.supplier.dto.request.SupplierCreateRequest;
import org.example.supplier.dto.request.SupplierUpdateRequest;
import org.example.supplier.entity.Supplier;
import org.example.supplier.entity.SupplierStatus;
import org.example.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SupplierServiceImplTest {

    @Test
    void createUpdateAndDeactivateSupplier() {
        SupplierRepository repository = mock(SupplierRepository.class);
        SupplierServiceImpl service = new SupplierServiceImpl(repository);

        when(repository.save(any(Supplier.class))).thenAnswer(inv -> {
            Supplier s = inv.getArgument(0);
            if (s.getId() == null) s.setId(7L);
            return s;
        });

        SupplierCreateRequest create = new SupplierCreateRequest();
        create.setName("  Acme Corp  ");
        create.setEmail(" sales@acme.example ");
        var created = service.create(create);
        assertEquals("Acme Corp", created.getName());
        assertEquals("sales@acme.example", created.getEmail());

        Supplier entity = new Supplier();
        entity.setId(7L);
        entity.setName("Acme Corp");
        when(repository.findById(7L)).thenReturn(Optional.of(entity));

        SupplierUpdateRequest blankName = new SupplierUpdateRequest();
        blankName.setName("   ");
        assertThrows(BadRequestException.class, () -> service.update(7L, blankName));

        service.deactivate(7L);
        assertEquals(SupplierStatus.INACTIVE, entity.getStatus());
    }
}
