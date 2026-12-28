package org.example.address.service;

import lombok.RequiredArgsConstructor;
import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.request.AddressUpdateRequest;
import org.example.address.dto.response.AddressResponse;
import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.order.repository.OrderRepository;
import org.example.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public AddressResponse create(User user, AddressCreateRequest request) {
        Address address = new Address();
        address.setUser(user);
        address.setFullName(request.getFullName().trim());
        address.setPhone(request.getPhone().trim());
        address.setProvince(trimToNull(request.getProvince()));
        address.setDistrict(trimToNull(request.getDistrict()));
        address.setCommune(trimToNull(request.getCommune()));
        address.setStreet(trimToNull(request.getStreet()));
        address.setHouseNumber(trimToNull(request.getHouseNumber()));
        address.setDefault(request.isDefault() || !addressRepository.existsByUserId(user.getId()));
        if (address.isDefault()) {
            clearDefaultAddresses(user.getId(), null);
        }
        return AddressResponse.from(addressRepository.save(address));
    }

    @Override
    public List<AddressResponse> getMine(User user) {
        return addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(user.getId())
                .stream().map(AddressResponse::from).toList();
    }

    @Override
    public AddressResponse getMineById(User user, Long addressId) {
        return AddressResponse.from(loadOwnedAddress(user, addressId));
    }

    @Override
    @Transactional
    public AddressResponse update(User user, Long addressId, AddressUpdateRequest request) {
        Address address = loadOwnedAddress(user, addressId);
        if (request.getFullName() != null) {
            if (request.getFullName().isBlank()) {
                throw new BadRequestException("Full name must not be blank");
            }
            address.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null) {
            if (request.getPhone().isBlank()) {
                throw new BadRequestException("Phone must not be blank");
            }
            address.setPhone(request.getPhone().trim());
        }
        if (request.getProvince() != null) {
            address.setProvince(trimToNull(request.getProvince()));
        }
        if (request.getDistrict() != null) {
            address.setDistrict(trimToNull(request.getDistrict()));
        }
        if (request.getCommune() != null) {
            address.setCommune(trimToNull(request.getCommune()));
        }
        if (request.getStreet() != null) {
            address.setStreet(trimToNull(request.getStreet()));
        }
        if (request.getHouseNumber() != null) {
            address.setHouseNumber(trimToNull(request.getHouseNumber()));
        }
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            clearDefaultAddresses(user.getId(), addressId);
            address.setDefault(true);
        } else if (Boolean.FALSE.equals(request.getIsDefault())) {
            address.setDefault(false);
        }
        return AddressResponse.from(addressRepository.save(address));
    }

    @Override
    @Transactional
    public void delete(User user, Long addressId) {
        Address address = loadOwnedAddress(user, addressId);
        if (orderRepository.existsByAddressId(addressId)) {
            throw new BadRequestException("Cannot delete an address that is used by existing orders");
        }
        boolean wasDefault = address.isDefault();
        addressRepository.delete(address);
        if (wasDefault) {
            addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(user.getId()).stream()
                    .filter(remaining -> !remaining.getId().equals(addressId))
                    .findFirst()
                    .ifPresent(next -> {
                        next.setDefault(true);
                        addressRepository.save(next);
                    });
        }
    }

    private Address loadOwnedAddress(User user, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));
    }

    private void clearDefaultAddresses(Long userId, Long excludedAddressId) {
        addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(userId).stream()
                .filter(existing -> existing.isDefault() && !existing.getId().equals(excludedAddressId))
                .forEach(existing -> existing.setDefault(false));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
