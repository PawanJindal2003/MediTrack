package com.airtribe.meditrack.repository.impls;

import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.repository.BillRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BillRepositoryImpl implements BillRepository {
    private static final BillRepositoryImpl INSTANCE = new BillRepositoryImpl();

    private final Map<Long, Bill> billsById = new HashMap<>();
    private final Map<Long, Long> billIdByAppointmentId = new HashMap<>();

    private BillRepositoryImpl() {
    }

    public static BillRepositoryImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public void save(Bill bill) {
        if (bill.getId() == null) {
            throw new IllegalArgumentException("Bill id is required before save.");
        }
        billsById.put(bill.getId(), bill);
        billIdByAppointmentId.put(bill.getAppointmentId(), bill.getId());
    }

    @Override
    public Bill getById(Long billId) {
        return billsById.get(billId);
    }

    @Override
    public Bill getByAppointmentId(Long appointmentId) {
        Long billId = billIdByAppointmentId.get(appointmentId);
        return billId == null ? null : billsById.get(billId);
    }

    public List<Bill> getAllBills() {
        return new ArrayList<>(billsById.values());
    }
}