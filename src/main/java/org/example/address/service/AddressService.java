package org.example.address.service;

import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.response.AddressResponse;

import java.util.List;

public interface AddressService {
    AddressResponse create(String email, AddressCreateRequest request);

    List<AddressResponse> getMine(String email);
}
