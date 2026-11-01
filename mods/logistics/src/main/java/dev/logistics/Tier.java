package dev.logistics;

public enum Tier {
    LOW("low", 8, 20), MEDIUM("medium", 4, 10), HIGH("high", 2, 5);
    public final String id;
    public final int beltTicks, inserterTicks;
    Tier(String id, int beltTicks, int inserterTicks) { this.id=id; this.beltTicks=beltTicks; this.inserterTicks=inserterTicks; }
    public int beltTicks() { return LogisticsConfig.BELT[ordinal()].get(); }
    public int inserterTicks() { return LogisticsConfig.ARM[ordinal()].get(); }
}
