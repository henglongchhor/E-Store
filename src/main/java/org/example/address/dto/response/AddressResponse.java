package org.example.address.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.address.entity.Address;

@Getter
@Builder
public class AddressResponse {

    private Long id;
    private String fullName;
    private String phone;
    private String province;
    private String district;
    private String commune;
    private String street;
    private String houseNumber;
    private boolean isDefault;

    public static AddressResponse from(Address address) {
        return AddressResponse.builder()
                .id(address.getId())
                .fullName(address.getFullName())
                .phone(address.getPhone())
                .province(address.getProvince())
                .district(address.getDistrict())
                .commune(address.getCommune())
                .street(address.getStreet())
                .houseNumber(address.getHouseNumber())
                .isDefault(address.isDefault())
                .build();
    }
}
