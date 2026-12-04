-- Al eliminar una cuenta, lo que ella hizo se conserva: pasa a quedar sin autor en vez de impedir el borrado.
ALTER TABLE stored_files
    DROP CONSTRAINT IF EXISTS stored_files_uploaded_by_fkey,
    ADD CONSTRAINT stored_files_uploaded_by_fkey FOREIGN KEY (uploaded_by) REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE inventory_movements
    DROP CONSTRAINT IF EXISTS inventory_movements_user_id_fkey,
    ADD CONSTRAINT inventory_movements_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE audit_logs
    DROP CONSTRAINT IF EXISTS audit_logs_user_id_fkey,
    ADD CONSTRAINT audit_logs_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;
