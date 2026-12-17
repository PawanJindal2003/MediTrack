package com.airtribe.meditrack.entity;

import java.util.Date;

public class Person extends MedicalEntity {

    private String firstName;
    private String middleName;
    private String lastName;
    private String contactNumber;
    private Integer age;
    private Date dateOfBirth;
    private String address;
    private String gender;

    @Override
    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    @Override
    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public Date getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(Date dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    @Override
    public String getSearchableText() {
        return (nullToEmpty(firstName) + " " + nullToEmpty(middleName) + " " + nullToEmpty(lastName)).trim();
    }

    @Override
    protected Person clone() throws CloneNotSupportedException {
        Person copy = (Person) super.clone();
        if (dateOfBirth != null) {
            copy.dateOfBirth = new Date(dateOfBirth.getTime());
        }
        return copy;
    }
}