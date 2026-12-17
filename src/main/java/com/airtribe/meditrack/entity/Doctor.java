package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.dtos.BillSummary;
import com.airtribe.meditrack.enums.BillStatus;
import com.airtribe.meditrack.enums.Specialization;
import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.util.Validator;

public class Doctor extends Person implements Payable {

    private Long departmentId;
    private Specialization speciality;
    private String licenseNumber;
    private Integer yearsOfExperience;
    private Long consultationFee;
    private String status;

    public Long getDepartmentId() {
        return departmentId;
    }

    public Specialization getSpeciality() {
        return speciality;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public Long getConsultationFee() {
        return consultationFee;
    }

    public String getStatus() {
        return status;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public void setSpeciality(Specialization speciality) {
        this.speciality = speciality;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public void setConsultationFee(Long consultationFee) {
        this.consultationFee = consultationFee;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String getSearchableText() {
        String base = super.getSearchableText();
        if (speciality == null) {
            return base;
        }
        return (base + " " + speciality.name()).trim();
    }

    /** Consultation quote before a bill is issued (polymorphic {@link Payable#generateBill}). */
    @Override
    public BillSummary generateBill(long appointmentId, long discountAmount) {
        long fee = consultationFee == null ? 0L : consultationFee;
        Validator.requireDiscountNotAboveSubtotal(discountAmount, fee);
        long tax = calculateTax(fee);
        long total = fee + tax - discountAmount;
        return new BillSummary(
                0L,
                appointmentId,
                fee,
                tax,
                discountAmount,
                total,
                BillStatus.Draft);
    }
}