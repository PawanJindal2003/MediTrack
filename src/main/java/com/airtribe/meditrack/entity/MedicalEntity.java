package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Searchable;

public abstract class MedicalEntity implements Searchable, Cloneable {

    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public abstract String getFirstName();

    public abstract String getLastName();

    @Override
    public String getSearchableText() {
        return (nullToEmpty(getFirstName()) + " " + nullToEmpty(getLastName())).trim();
    }

    @Override
    protected MedicalEntity clone() throws CloneNotSupportedException {
        return (MedicalEntity) super.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        MedicalEntity that = (MedicalEntity) other;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id == null ? 0 : id.hashCode();
    }

    protected static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}