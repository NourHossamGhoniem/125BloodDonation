package bloodbank.shared;

/** Shared enum. Default shelf life follows BR-02 (WHOLE_BLOOD is our own default, see docs). */
public enum ComponentType {
    WHOLE_BLOOD(35),
    RED_CELLS(42),
    PLATELETS(5),
    PLASMA(365);

    private final int defaultShelfLifeDays;

    ComponentType(int defaultShelfLifeDays) {
        this.defaultShelfLifeDays = defaultShelfLifeDays;
    }

    public int getDefaultShelfLifeDays() {
        return defaultShelfLifeDays;
    }
}
