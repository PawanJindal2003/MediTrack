package com.airtribe.meditrack.billing;

import com.airtribe.meditrack.config.AppConfiguration;

public class StandardBillingStrategy implements BillingStrategy {

    @Override
    public long calculateTax(long subTotal) {
        return Math.round(subTotal * AppConfiguration.getInstance().getTaxRate());
    }
}