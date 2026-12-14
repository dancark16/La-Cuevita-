-- El número de factura interno se guarda en la base: antes volvía a 1 en cada reinicio del servidor.
CREATE SEQUENCE invoice_number_seq START 1;

SELECT setval('invoice_number_seq',
              COALESCE(MAX(CAST(RIGHT(invoice_number, 9) AS BIGINT)), 0) + 1,
              false)
FROM invoices;
