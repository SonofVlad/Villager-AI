package com.sonofvlad.villagerlullaby;

public enum VillagerMode {
    GOLD_EXEMPT("gold exempt"),
    EMERALD_STASIS("emerald stasis"),
    TRADING("trading"),
    EMERGENCY("emergency awake"),
    FULL("full AI"),
    THROTTLED("throttled");

    private final String label;

    VillagerMode(String label) {
        this.label = label;
    }

    public String label() {
        return this.label;
    }
}
