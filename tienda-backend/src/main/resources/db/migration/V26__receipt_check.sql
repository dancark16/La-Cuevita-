-- Revisión automática del comprobante: lo que se leyó y el número para no aceptar el mismo dos veces.
ALTER TABLE orders
    ADD COLUMN receipt_number VARCHAR(40),
    ADD COLUMN receipt_check  TEXT;

CREATE INDEX idx_orders_receipt_number ON orders (receipt_number) WHERE receipt_number IS NOT NULL;
