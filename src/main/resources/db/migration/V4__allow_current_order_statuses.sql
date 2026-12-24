ALTER TABLE orders
    DROP CONSTRAINT IF EXISTS orders_order_status_check;

ALTER TABLE orders
    ADD CONSTRAINT chk_orders_order_status CHECK (
        order_status IN (
            'PENDING',
            'CONFIRMED',
            'PREPARING',
            'PROCESSING',
            'SHIPPING',
            'SHIPPED',
            'DELIVERED',
            'CANCELLED'
        )
    );
