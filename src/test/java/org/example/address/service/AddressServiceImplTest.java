package org.example.address.service;

import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.request.AddressUpdateRequest;
import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.order.repository.OrderRepository;
import org.example.user.entity.User;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AddressServiceImplTest {

    @Test
    void firstAddressAutomaticallyBecomesDefault() {
        AddressRepository addressRepository = mock(AddressRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        AddressServiceImpl service = new AddressServiceImpl(addressRepository, orderRepository);

        User user = user(1L);
        when(addressRepository.existsByUserId(1L)).thenReturn(false);
        when(addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(1L)).thenReturn(List.of());
        when(addressRepository.save(any(Address.class))).thenAnswer(inv -> {
            Address saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        AddressCreateRequest request = new AddressCreateRequest();
        request.setFullName("  Alice  ");
        request.setPhone(" 012345678 ");
        request.setDefault(false);

        var response = service.create(user, request);

        assertEquals(10L, response.getId());
        assertEquals("Alice", response.getFullName());
        assertEquals("012345678", response.getPhone());
        assertTrue(response.isDefault());
    }

    @Test
    void updateTogglesDefaultAndClearsPreviousDefault() {
        AddressRepository addressRepository = mock(AddressRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        AddressServiceImpl service = new AddressServiceImpl(addressRepository, orderRepository);

        User user = user(1L);
        Address existingDefault = address(10L, user, true);
        Address target = address(11L, user, false);
        when(addressRepository.findByIdAndUserId(11L, 1L)).thenReturn(Optional.of(target));
        when(addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(1L))
                .thenReturn(List.of(existingDefault, target));
        when(addressRepository.save(target)).thenReturn(target);

        AddressUpdateRequest request = new AddressUpdateRequest();
        request.setFullName("Updated Name");
        request.setIsDefault(true);

        var response = service.update(user, 11L, request);

        assertEquals("Updated Name", response.getFullName());
        assertTrue(response.isDefault());
        assertFalse(existingDefault.isDefault());
    }

    @Test
    void deleteRejectsAddressReferencedByOrders() {
        AddressRepository addressRepository = mock(AddressRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        AddressServiceImpl service = new AddressServiceImpl(addressRepository, orderRepository);

        User user = user(1L);
        Address target = address(10L, user, true);
        when(addressRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(target));
        when(orderRepository.existsByAddressId(10L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> service.delete(user, 10L));
    }

    @Test
    void deletingDefaultAddressPromotesAnotherRemainingAddress() {
        AddressRepository addressRepository = mock(AddressRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        AddressServiceImpl service = new AddressServiceImpl(addressRepository, orderRepository);

        User user = user(1L);
        Address currentDefault = address(10L, user, true);
        Address backup = address(11L, user, false);
        when(addressRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(currentDefault));
        when(orderRepository.existsByAddressId(10L)).thenReturn(false);
        when(addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(1L)).thenReturn(List.of(backup));

        service.delete(user, 10L);

        verify(addressRepository).delete(currentDefault);
        assertTrue(backup.isDefault());
        verify(addressRepository).save(backup);
    }

    @Test
    void getMineByIdRejectsOtherUsersAddress() {
        AddressRepository addressRepository = mock(AddressRepository.class);
        AddressServiceImpl service = new AddressServiceImpl(addressRepository, mock(OrderRepository.class));

        when(addressRepository.findByIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getMineById(user(2L), 10L));
    }

    private User user(Long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    private Address address(Long id, User user, boolean isDefault) {
        Address a = new Address();
        a.setId(id);
        a.setUser(user);
        a.setFullName("Customer");
        a.setPhone("123456");
        a.setDefault(isDefault);
        return a;
    }
}
