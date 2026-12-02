package com.kve.common.trade;

public final class TradeTypeDescriptor {

    public String entityTypeId = "";
    public String displayName = "";
    /** blank = no extra mod required beyond whatever {@code entityTypeId}'s namespace implies. */
    public String requiresMod = "";
    public boolean abstractVillagerCompatible = false;
    /**
     * Chain of public no-arg getters, separated by '.', that returns the mod's own "profession" on a live
     * instance, e.g. Ribbits: {@code "getRibbitData.getProfession"} (the result becomes an id via
     * getId()/ResourceLocation, see {@link MerchantTypeDetector#professionOf}). Optional: without it a generic
     * reflection lookup is tried.
     */
    public String professionGetter = "";
    /** The mod's own profession ids to offer in the picker (besides those seen in the world). Optional. */
    public java.util.List<String> professions = new java.util.ArrayList<>();

    public TradeTypeDescriptor() {}

    public String effectiveDisplayName() {
        return (displayName == null || displayName.isBlank()) ? entityTypeId : displayName;
    }
}
