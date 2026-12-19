package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;

/** One line of a blood request: group + component + quantity. (Sara) */
public class RequestItem {
    private final BloodGroup bloodGroup;
    private final ComponentType component;
    private final int quantity;

    public RequestItem(BloodGroup bloodGroup, ComponentType component, int quantity) {
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.quantity = quantity;
    }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public ComponentType getComponent() { return component; }
    public int getQuantity() { return quantity; }

    @Override
    public String toString() { return quantity + " x " + bloodGroup + " " + component; }
}
