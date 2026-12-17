package com.airtribe.meditrack.entity;

public class Patient extends Person {

    private String medicalRecordNumber;
    private String bloodGroup;
    private String emergencyContactNumber;
    private Boolean status;

    public String getMedicalRecordNumber() {
        return medicalRecordNumber;
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public String getEmergencyContactNumber() {
        return emergencyContactNumber;
    }

    public Boolean getStatus() {
        return status;
    }

    public void setMedicalRecordNumber(String medicalRecordNumber) {
        this.medicalRecordNumber = medicalRecordNumber;
    }

    public void setBloodGroup(String bloodGroup) {
        this.bloodGroup = bloodGroup;
    }

    public void setEmergencyContactNumber(String emergencyContactNumber) {
        this.emergencyContactNumber = emergencyContactNumber;
    }

    public void setStatus(Boolean status) {
        this.status = status;
    }

    @Override
    public Patient clone() {
        try {
            return (Patient) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Patient is Cloneable", e);
        }
    }
}