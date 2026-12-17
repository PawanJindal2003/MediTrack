package com.airtribe.meditrack.factory;

import com.airtribe.meditrack.billing.BillingStrategy;
import com.airtribe.meditrack.billing.StandardBillingStrategy;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.enums.BillStatus;
import com.airtribe.meditrack.util.Validator;

public final class BillFactory {

    private static final BillingStrategy DEFAULT_STRATEGY = new StandardBillingStrategy();

    private BillFactory() {
    }

    public static Bill createIssuedConsultationBill(Long appointmentId, long consultationFee, long discountAmount) {
        return build(appointmentId, consultationFee, discountAmount, BillStatus.Issued);
    }

    public static Bill createDraftConsultationBill(Long appointmentId, long consultationFee, long discountAmount) {
        return build(appointmentId, consultationFee, discountAmount, BillStatus.Draft);
    }

    private static Bill build(Long appointmentId, long consultationFee, long discountAmount, BillStatus status) {
        Validator.requirePositiveId(appointmentId, "appointment");
        Validator.requireNonNegativeAmount(consultationFee, "Consultation fee");
        Validator.requireDiscountNotAboveSubtotal(discountAmount, consultationFee);

        Bill bill = new Bill();
        bill.setAppointmentId(appointmentId);
        bill.setSubTotal(consultationFee);
        bill.setDiscountAmount(discountAmount);
        bill.setTaxAmount(DEFAULT_STRATEGY.calculateTax(consultationFee));
        bill.setStatus(status);
        return bill;
    }
}