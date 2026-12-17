package com.airtribe.meditrack.service;

import com.airtribe.meditrack.dtos.BillSummary;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.enums.AppointmentStatus;
import com.airtribe.meditrack.enums.BillStatus;
import com.airtribe.meditrack.factory.BillFactory;
import com.airtribe.meditrack.repository.BillRepository;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.repository.impls.BillRepositoryImpl;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.util.ArrayList;
import java.util.List;

public class BillingService {

    private final BillRepository billRepository;
    private final AppointmentService appointmentService;
    private final DoctorRepository doctorRepository;

    public BillingService(
            BillRepository billRepository,
            AppointmentService appointmentService,
            DoctorRepository doctorRepository) {
        this.billRepository = billRepository;
        this.appointmentService = appointmentService;
        this.doctorRepository = doctorRepository;
    }

    public String generateBillForAppointment(Long appointmentId, long discountAmount) {
        Appointment appointment = appointmentService.getAppointmentById(appointmentId);
        if (appointment.getAppointmentStatus() != AppointmentStatus.Completed) {
            return "Bill can only be generated for Completed appointments. Current status: "
                    + appointment.getAppointmentStatus();
        }
        if (billRepository.getByAppointmentId(appointmentId) != null) {
            return "A bill already exists for appointment id: " + appointmentId;
        }

        Doctor doctor = doctorRepository.getDoctor(appointment.getDoctorId());
        if (doctor == null) {
            return "Doctor not found for this appointment.";
        }
        long fee = doctor.getConsultationFee() == null ? 0L : doctor.getConsultationFee();

        Bill bill = BillFactory.createIssuedConsultationBill(appointmentId, fee, discountAmount);
        bill.setId(IdGenerator.nextBillId());
        billRepository.save(bill);
        return "Bill generated. Bill id: " + bill.getId()
                + ", total: " + bill.getTotalAmount()
                + " (status: " + bill.getStatus() + ")";
    }

    public Bill getBillById(Long billId) {
        Bill bill = billRepository.getById(billId);
        Validator.requireFound(bill, "Bill", billId);
        return bill;
    }

    public Bill getBillByAppointmentId(Long appointmentId) {
        Bill bill = billRepository.getByAppointmentId(appointmentId);
        if (bill == null) {
            throw new InvalidDataException("No bill found for appointment id: " + appointmentId);
        }
        return bill;
    }

    public BillSummary getBillSummary(Long billId) {
        return toSummary(getBillById(billId));
    }

    public String markBillPaid(Long billId) {
        Bill bill = getBillById(billId);
        if (bill.getStatus() == BillStatus.Cancelled) {
            return "Cannot pay a cancelled bill.";
        }
        if (bill.getStatus() == BillStatus.Paid) {
            return "Bill is already paid.";
        }
        bill.setStatus(BillStatus.Paid);
        billRepository.save(bill);
        return "Bill marked as Paid. Bill id: " + billId;
    }

    public List<BillSummary> listAllBillSummaries() {
        List<BillSummary> summaries = new ArrayList<>();
        if (billRepository instanceof BillRepositoryImpl impl) {
            for (Bill bill : impl.getAllBills()) {
                summaries.add(toSummary(bill));
            }
        }
        return summaries;
    }

    private static BillSummary toSummary(Bill bill) {
        long appointmentId = bill.getAppointmentId() == null ? 0L : bill.getAppointmentId();
        return bill.generateBill(appointmentId, bill.getDiscountAmount());
    }
}