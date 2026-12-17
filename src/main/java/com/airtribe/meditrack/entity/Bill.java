package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.dtos.BillSummary;
import com.airtribe.meditrack.enums.BillStatus;
import com.airtribe.meditrack.interfaces.Payable;

public class Bill implements Payable {

    private Long id;
    private Long appointmentId;
    private long subTotal;
    private long taxAmount;
    private long discountAmount;
    private BillStatus status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public long getSubTotal() {
        return subTotal;
    }

    public void setSubTotal(long subTotal) {
        this.subTotal = subTotal;
    }

    public long getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(long taxAmount) {
        this.taxAmount = taxAmount;
    }

    public long getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(long discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BillStatus getStatus() {
        return status;
    }

    public void setStatus(BillStatus status) {
        this.status = status;
    }

    public long getTotalAmount() {
        return subTotal + taxAmount - discountAmount;
    }

    /** Issued bill totals (polymorphic {@link Payable#generateBill}). */
    @Override
    public BillSummary generateBill(long appointmentId, long discountAmount) {
        long billId = id == null ? 0L : id;
        long appt = this.appointmentId != null ? this.appointmentId : appointmentId;
        return new BillSummary(
                billId,
                appt,
                subTotal,
                taxAmount,
                discountAmount,
                getTotalAmount(),
                status);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Bill that)) {
            return false;
        }
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id == null ? 0 : id.hashCode();
    }
}