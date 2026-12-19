package org.example.address.service;

import lombok.RequiredArgsConstructor;
import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.response.AddressResponse;
import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.common.exception.ResourceNotFoundException;
import org.example.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public AddressResponse create(String email, AddressCreateRequest request) {
        var user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        Address address = new Address();
        address.setUser(user);
        address.setFullName(request.getFullName().trim());
        address.setPhone(request.getPhone().trim());
        address.setProvince(request.getProvince());
        address.setDistrict(request.getDistrict());
        address.setCommune(request.getCommune());
        address.setStreet(request.getStreet());
        address.setHouseNumber(request.getHouseNumber());
        address.setDefault(request.isDefault() || !addressRepository.existsByUserId(user.getId()));
        if (address.isDefault()) {
            addressRepository.findByUserEmailIgnoreCaseOrderByIsDefaultDescIdAsc(email)
                    .forEach(existing -> existing.setDefault(false));
        }
        return AddressResponse.from(addressRepository.save(address));
    }

    @Override
    public List<AddressResponse> getMine(String email) {
        return addressRepository.findByUserEmailIgnoreCaseOrderByIsDefaultDescIdAsc(email)
                .stream().map(AddressResponse::from).toList();
    }
}
