package com.tienda.receipts;

import java.util.List;

/**
 * Resultado de revisar un comprobante.
 *
 * @param number     número de comprobante leído (sirve para detectar que se reutilice)
 * @param rejection  motivo por el que no se acepta, para mostrar a la clienta; null si se acepta
 * @param rejectedBy comprobación que lo rechazó (para el registro)
 */
public record ReceiptReport(String number, List<Check> checks, String rejection, String rejectedBy) {

    public enum Status { OK, REVIEW }

    public record Check(String code, String label, Status status, String detail) {
    }

    public boolean rejected() {
        return rejection != null;
    }
}
