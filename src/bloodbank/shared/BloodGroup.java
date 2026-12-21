package bloodbank.shared;

/** Shared enum (agreed by all four members). Same values as the Phase 1 class diagram. */
public enum BloodGroup {
    A_POS("A+"), A_NEG("A-"), B_POS("B+"), B_NEG("B-"),
    AB_POS("AB+"), AB_NEG("AB-"), O_POS("O+"), O_NEG("O-");

    private final String label;

    BloodGroup(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isRhPositive() {
        return label.endsWith("+");
    }

    /** ABO part only: "A", "B", "AB" or "O". */
    public String abo() {
        return label.substring(0, label.length() - 1);
    }

    /**
     * Red cell compatibility (Phase 1, section 2.3 table).
     * Can a patient of THIS group receive red cells from a donor of group {@code donor}?
     */
    public boolean canReceiveRedCellsFrom(BloodGroup donor) {
        boolean rhOk = this.isRhPositive() || !donor.isRhPositive();
        boolean aboOk = donor.abo().equals("O") || this.abo().equals("AB") || donor.abo().equals(this.abo());
        return rhOk && aboOk;
    }

    /**
     * Plasma rule is reversed (Phase 1: "AB plasma can be given to all groups").
     * Rh is ignored for plasma.
     */
    public boolean canReceivePlasmaFrom(BloodGroup donor) {
        String unitAbo = donor.abo();
        String patientAbo = this.abo();
        return unitAbo.equals("AB") || unitAbo.equals(patientAbo) || patientAbo.equals("O");
    }

    @Override
    public String toString() {
        return label;
    }
}
