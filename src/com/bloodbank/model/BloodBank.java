package com.bloodbank.model;

/**
 * BloodBank
 * Owner: Shared (Kareem stock + Sama drives/slots)
 *
 * Nour added the basic fields (used by ManageBloodBanksPanel).
 * Kareem: add stock methods (getAvailableUnits, getStockLevel, checkLowStock, removeExpiredUnits).
 * Sama: add drives / appointment slots.
 */
public class BloodBank {

    private static int nextId = 1;

    private int bankId;
    private String name;
    private String address;
    private String phone;
    private String workingHours;

    public BloodBank(String name, String address, String phone, String workingHours) {
        this.bankId = nextId++;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.workingHours = workingHours;
    }

    public int getBankId() { return bankId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getPhone() { return phone; }
    public String getWorkingHours() { return workingHours; }

    public void setName(String name) { this.name = name; }
    public void setAddress(String address) { this.address = address; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }

    @Override
    public String toString() {
        return name;
    }
}
