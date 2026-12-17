package com.airtribe.meditrack.config;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.util.ClinicHours;

public final class AppConfiguration {

    private static final AppConfiguration INSTANCE = new AppConfiguration();

    private final String clinicName;
    private final double taxRate;

    private AppConfiguration() {
        this.clinicName = "MediTrack Clinic";
        this.taxRate = Constants.TAX_RATE;
    }

    public static AppConfiguration getInstance() {
        return INSTANCE;
    }

    public String getClinicName() {
        return clinicName;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public String getWorkingHoursLabel() {
        return ClinicHours.workingHoursDescription();
    }
}