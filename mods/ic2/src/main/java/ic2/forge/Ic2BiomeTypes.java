package ic2.forge;

import ic2.core.IC2;
import ic2.core.proxy.EnvProxy.BiomeType;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/** Adapts legacy IC2 categories using reloadable private tags, without tagging other mods globally. */
final class Ic2BiomeTypes {
  private static final Map<BiomeType, TagKey<Biome>> TAGS = new EnumMap<>(BiomeType.class);

  static {
    for (BiomeType type : BiomeType.values()) {
      TAGS.put(type, TagKey.create(Registries.BIOME,
          IC2.getIdentifier("biome_types/" + type.name().toLowerCase(Locale.ROOT))));
    }
  }

  private Ic2BiomeTypes() {}

  static boolean hasType(Holder<Biome> biome, BiomeType type) {
    return biome.is(TAGS.get(type));
  }

  static Set<BiomeType> getTypes(Holder<Biome> biome) {
    // Query the holder every time: tags may change during a data-pack reload.
    Set<BiomeType> result = EnumSet.noneOf(BiomeType.class);
    for (BiomeType type : BiomeType.values()) {
      if (hasType(biome, type)) result.add(type);
    }
    return result;
  }
}
