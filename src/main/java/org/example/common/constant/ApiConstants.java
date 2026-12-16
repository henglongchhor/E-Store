package org.example.common.constant;

public final class ApiConstants {

    private ApiConstants() {
    }

    public static final String BASE_API = AppConstants.API_V1_PREFIX;
    public static final String CATEGORIES_ENDPOINT = BASE_API + "/categories";
    public static final String USERS_ENDPOINT = BASE_API + "/users";
    public static final String BRANDS_ENDPOINT = BASE_API + "/brands";
    public static final String PRODUCTS_ENDPOINT = BASE_API + "/products";
    public static final String ORDERS_ENDPOINT = BASE_API + "/orders";
}
