package org.example.address.service;

import lombok.RequiredArgsConstructor;
import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.response.AddressResponse;
import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;

    @Override
    @Transactional
    public AddressResponse create(User user, AddressCreateRequest request) {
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
            addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(user.getId())
                    .forEach(existing -> existing.setDefault(false));
        }
        return AddressResponse.from(addressRepository.save(address));
    }

    @Override
    public List<AddressResponse> getMine(User user) {
        return addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(user.getId())
                .stream().map(AddressResponse::from).toList();
    }
}
