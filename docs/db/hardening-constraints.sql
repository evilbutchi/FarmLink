ALTER TABLE products DROP CONSTRAINT IF EXISTS chk_products_price_stock;
ALTER TABLE products ADD CONSTRAINT chk_products_price_stock CHECK (price > 0 AND quantity >= 0);

ALTER TABLE orders DROP CONSTRAINT IF EXISTS chk_orders_total;
ALTER TABLE orders ADD CONSTRAINT chk_orders_total CHECK (total >= 0);

ALTER TABLE order_items DROP CONSTRAINT IF EXISTS chk_order_items_values;
ALTER TABLE order_items ADD CONSTRAINT chk_order_items_values CHECK (quantity > 0 AND unit_price > 0);

DO $$
DECLARE fk record;
BEGIN
    FOR fk IN SELECT conname FROM pg_constraint
        WHERE conrelid = 'password_reset_tokens'::regclass AND contype = 'f'
    LOOP
        EXECUTE format('ALTER TABLE password_reset_tokens DROP CONSTRAINT %I', fk.conname);
    END LOOP;
END $$;
ALTER TABLE password_reset_tokens ADD CONSTRAINT fk_prt_user_cascade
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

ALTER TABLE cart_items ENABLE ROW LEVEL SECURITY;
