package com.airtribe.meditrack.dtos;

import com.airtribe.meditrack.enums.BillStatus;

public final class BillSummary {
    private final long billId;
    private final long appointmentId;
    private final long subTotal;
    private final long taxAmount;
    private final long discountAmount;
    private final long totalAmount;
    private final BillStatus status;

    public BillSummary(
            long billId,
            long appointmentId,
            long subTotal,
            long taxAmount,
            long discountAmount,
            long totalAmount,
            BillStatus status) {
        this.billId = billId;
        this.appointmentId = appointmentId;
        this.subTotal = subTotal;
        this.taxAmount = taxAmount;
        this.discountAmount = discountAmount;
        this.totalAmount = totalAmount;
        this.status = status;
    }

    public long getBillId() {
        return billId;
    }

    public long getAppointmentId() {
        return appointmentId;
    }

    public long getSubTotal() {
        return subTotal;
    }

    public long getTaxAmount() {
        return taxAmount;
    }

    public long getDiscountAmount() {
        return discountAmount;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public BillStatus getStatus() {
        return status;
    }
}