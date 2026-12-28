package org.example.address.service;

import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.request.AddressUpdateRequest;
import org.example.address.dto.response.AddressResponse;
import org.example.user.entity.User;

import java.util.List;

public interface AddressService {
    AddressResponse create(User user, AddressCreateRequest request);

    List<AddressResponse> getMine(User user);

    AddressResponse getMineById(User user, Long addressId);

    AddressResponse update(User user, Long addressId, AddressUpdateRequest request);

    void delete(User user, Long addressId);
}
