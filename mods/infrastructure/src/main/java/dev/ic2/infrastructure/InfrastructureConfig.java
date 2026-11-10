package dev.ic2.infrastructure;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class InfrastructureConfig {
  public static final ModConfigSpec SPEC;
  public static final Boring boring;
  public static final Quarry quarry;
  static {
    var builder = new ModConfigSpec.Builder();
    builder.push("balance");
    boring = new Boring(builder);
    quarry = new Quarry(builder);
    builder.pop();
    SPEC = builder.build();
  }
    public static class Boring {
      public final ModConfigSpec.IntValue contactInterval, contactEnergy;
      public final ModConfigSpec.DoubleValue contactDamage;
      public final ModConfigSpec.IntValue blockEnergy, fluidEnergy, placeEnergy, moveEnergy, stepTicks, generatorPower;
      public final ModConfigSpec.DoubleValue[] gearSpeed = new ModConfigSpec.DoubleValue[3];
      public final ModConfigSpec.DoubleValue[] gearEnergy = new ModConfigSpec.DoubleValue[3];
      public final ModConfigSpec.DoubleValue[] gearWear = new ModConfigSpec.DoubleValue[3];
      Boring(ModConfigSpec.Builder b) {
        b.comment("Player-driven boring machine trial balance. Restart after changes.").push("boringMachine");
        blockEnergy=b.defineInRange("blockEnergy",80,1,10000);
        fluidEnergy=b.defineInRange("fluidEnergy",160,1,10000);
        placeEnergy=b.defineInRange("placeEnergy",40,1,10000);
        moveEnergy=b.defineInRange("moveEnergy",20,1,10000);
        stepTicks=b.defineInRange("minimumStepTicks",20,5,1200);
        generatorPower=b.defineInRange("generatorEuPerTick",10,1,128);
        contactInterval=b.defineInRange("contactAttackIntervalTicks",10,10,1200);
        contactEnergy=b.defineInRange("contactAttackEnergy",20,1,10000);
        contactDamage=b.defineInRange("contactAttackDamage",4.0,.1,1000);
        String[] gears={"normal","fast","turbo"};
        for(int i=0;i<3;i++) {
          b.push(gears[i]);
          gearSpeed[i]=b.defineInRange("speedMultiplier",new double[]{1,2,4}[i],.1,16);
          gearEnergy[i]=b.defineInRange("energyMultiplier",new double[]{1,2,4}[i],1,64);
          gearWear[i]=b.defineInRange("wearPerMinedBlock",new double[]{1,1.5,2}[i],1,64);
          b.pop();
        }
        b.pop();
      }
    }

  public static final class Quarry {
    public final ModConfigSpec.IntValue blockEnergy, fluidEnergy, tntBlocks, interval, maxSpan, capacity;
    Quarry(ModConfigSpec.Builder b) {
      b.comment("Blast quarry trial balance; restart after changes.").push("blastQuarry");
      blockEnergy=b.defineInRange("euPerBlock",128,1,10000);
      fluidEnergy=b.defineInRange("extraEuPerFluid",256,1,10000);
      tntBlocks=b.defineInRange("blocksPerTnt",64,1,4096);
      interval=b.defineInRange("ticksPerBlast",32,5,1200);
      maxSpan=b.defineInRange("maximumSpan",32,3,64);
      capacity=b.defineInRange("energyCapacity",65536,1024,10000000);
      b.pop();
    }
  }

}
