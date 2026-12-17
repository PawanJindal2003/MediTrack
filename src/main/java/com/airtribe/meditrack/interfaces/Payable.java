package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.dtos.BillSummary;

public interface Payable {

    default long calculateTax(long subtotal) {
        if (subtotal < 0) {
            return 0;
        }
        return Math.round(subtotal * Constants.TAX_RATE);
    }

    BillSummary generateBill(long appointmentId, long discountAmount);
}