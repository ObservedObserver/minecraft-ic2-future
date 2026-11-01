package dev.logistics;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class LogisticsConfig {
    public static final ModConfigSpec SPEC;
    static final ModConfigSpec.IntValue[] BELT = new ModConfigSpec.IntValue[3];
    static final ModConfigSpec.IntValue[] ARM = new ModConfigSpec.IntValue[3];
    static {
        var builder = new ModConfigSpec.Builder();
        builder.comment("Prototype balance. Belt: ticks per quarter block. Inserter: ticks per single-item attempt.").push("transport");
        for (Tier tier : Tier.values()) {
            BELT[tier.ordinal()] = builder.defineInRange(tier.id + "BeltTicks", tier.beltTicks, 1, 1200);
            ARM[tier.ordinal()] = builder.defineInRange(tier.id + "InserterTicks", tier.inserterTicks, 1, 1200);
        }
        builder.pop();
        SPEC = builder.build();
    }
}
