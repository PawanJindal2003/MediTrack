package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Bill;


public interface BillRepository {
    void save(Bill bill);
    Bill getById(Long billId);
    Bill getByAppointmentId(Long appointmentId);
}
