package ic2.core.crop;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.crops.ICropType;
import ic2.core.ref.Ic2Blocks;
import ic2.core.util.Util;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;

public enum Ic2CropType implements StringRepresentable, ICropType {
  none("none", null, 0),
  weed("weed", Ic2Blocks.WEED_CROP, 4),
  wheat("wheat", Ic2Blocks.WHEAT_CROP, 7),
  carrots("carrots", Ic2Blocks.CARROTS_CROP, 3),
  potato("potato", Ic2Blocks.POTATO_CROP, 3),
  beetroots("beetroots", Ic2Blocks.BEETROOTS_CROP, 3),
  pumpkin("pumpkin", Ic2Blocks.PUMPKIN_CROP, 3),
  melon("melon", Ic2Blocks.MELON_CROP, 3),
  dandelion("dandelion", Ic2Blocks.DANDELION_CROP, 3),
  poppy("poppy", Ic2Blocks.POPPY_CROP, 3),
  blackthorn("blackthorn", Ic2Blocks.BLACKTHORN_CROP, 3),
  tulip("tulip", Ic2Blocks.TULIP_CROP, 3),
  cyazint("cyazint", Ic2Blocks.CYAZINT_CROP, 3),
  venomilia("venomilia", Ic2Blocks.VENOMILIA_CROP, 5),
  reed("reed", Ic2Blocks.REED_CROP, 2),
  stickyReed("sticky_reed", Ic2Blocks.STICKY_REED_CROP, 3),
  cocoa("cocoa", Ic2Blocks.COCOA_CROP, 3),
  flax("flax", Ic2Blocks.FLAX_CROP, 3),
  redMushroom("red_mushroom", Ic2Blocks.RED_MUSHROOM_CROP, 2),
  brownMushroom("brown_mushroom", Ic2Blocks.BROWN_MUSHROOM_CROP, 2),
  netherWart("nether_wart", Ic2Blocks.NETHER_WART_CROP, 2),
  terraWart("terra_wart", Ic2Blocks.TERRA_WART_CROP, 2),
  oakSapling("oak_sapling", Ic2Blocks.OAK_SAPLING_CROP, 4),
  spruceSapling("spruce_sapling", Ic2Blocks.SPRUCE_SAPLING_CROP, 4),
  birchSapling("birch_sapling", Ic2Blocks.BIRCH_SAPLING_CROP, 4),
  jungleSapling("jungle_sapling", Ic2Blocks.JUNGLE_SAPLING_CROP, 4),
  acaciaSapling("acacia_sapling", Ic2Blocks.ACACIA_SAPLING_CROP, 4),
  darkOakSapling("dark_oak_sapling", Ic2Blocks.DARK_OAK_SAPLING_CROP, 4),
  cherrySapling("cherry_sapling", Ic2Blocks.CHERRY_SAPLING_CROP, 4),
  ferru("ferru", Ic2Blocks.FERRU_CROP, 3),
  cyprium("cyprium", Ic2Blocks.CYPRIUM_CROP, 3),
  stagnium("stagnium", Ic2Blocks.STAGNIUM_CROP, 3),
  plumbiscus("plumbiscus", Ic2Blocks.PLUMBISCUS_CROP, 3),
  aurelia("aurelia", Ic2Blocks.AURELIA_CROP, 3),
  shining("shining", Ic2Blocks.SHINING_CROP, 3),
  redWheat("red_wheat", Ic2Blocks.RED_WHEAT_CROP, 6),
  coffee("coffee", Ic2Blocks.COFFEE_CROP, 4),
  hops("hops", Ic2Blocks.HOPS_CROP, 6),
  eatingPlant("eating_plant", Ic2Blocks.EATING_PLANT_CROP, 5),
  blazereed("blazereed", Ic2Blocks.BLAZEREED_CROP, 3),
  bobsYerUncleRanksBerries(
      "bobs_yer_uncle_ranks_berries", Ic2Blocks.BOBS_YER_UNCLE_RANKS_BERRIES_CROP, 3),
  corium("corium", Ic2Blocks.CORIUM_CROP, 3),
  corpse_plant("corpse_plant", Ic2Blocks.CORPSE_PLANT_CROP, 3),
  creeper_weed("creeper_weed", Ic2Blocks.CREEPER_WEED_CROP, 3),
  diareed("diareed", Ic2Blocks.DIAREED_CROP, 3),
  egg_plant("egg_plant", Ic2Blocks.EGG_PLANT_CROP, 2),
  ender_blossom("ender_blossom", Ic2Blocks.ENDER_BLOSSOM_CROP, 3),
  meat_rose("meat_rose", Ic2Blocks.MEAT_ROSE_CROP, 3),
  milk_wart("milk_wart", Ic2Blocks.MILK_WART_CROP, 2),
  oil_berries("oil_berries", Ic2Blocks.OIL_BERRIES_CROP, 2),
  slime_plant("slime_plant", Ic2Blocks.SLIME_PLANT_CROP, 3),
  spidernip("spidernip", Ic2Blocks.SPIDERNIP_CROP, 3),
  tearstalks("tearstalks", Ic2Blocks.TEARSTALKS_CROP, 3),
  withereed("withereed", Ic2Blocks.WITHEREED_CROP, 3),
  torchflower("torchflower", Ic2Blocks.TORCHFLOWER_CROP, 2),
  pitcherPlant("pitcher_plant", Ic2Blocks.PITCHER_PLANT_CROP, 4),
  cornflower("cornflower", Ic2Blocks.CORNFLOWER_CROP, 3),
  lilyOfTheValley("lily_of_the_valley", Ic2Blocks.LILY_OF_THE_VALLEY_CROP, 3),
  witherRose("wither_rose", Ic2Blocks.WITHER_ROSE_CROP, 3),
  blueOrchid("blue_orchid", Ic2Blocks.BLUE_ORCHID_CROP, 3),
  allium("allium", Ic2Blocks.ALLIUM_CROP, 3),
  azureBluet("azure_bluet", Ic2Blocks.AZURE_BLUET_CROP, 3),
  oxeyeDaisy("oxeye_daisy", Ic2Blocks.OXEYE_DAISY_CROP, 3),
  redTulip("red_tulip", Ic2Blocks.RED_TULIP_CROP, 3),
  orangeTulip("orange_tulip", Ic2Blocks.ORANGE_TULIP_CROP, 3),
  whiteTulip("white_tulip", Ic2Blocks.WHITE_TULIP_CROP, 3),
  pinkTulip("pink_tulip", Ic2Blocks.PINK_TULIP_CROP, 3),
  paleOakSapling("pale_oak_sapling", Ic2Blocks.PALE_OAK_SAPLING_CROP, 4),
  poplarSapling("poplar_sapling", Ic2Blocks.POPLAR_SAPLING_CROP, 4),
  mangrovePropagule("mangrove_propagule", Ic2Blocks.MANGROVE_PROPAGULE_CROP, 4),
  azalea("azalea", Ic2Blocks.AZALEA_CROP, 4),
  floweringAzalea("flowering_azalea", Ic2Blocks.FLOWERING_AZALEA_CROP, 4),
  bamboo("bamboo", Ic2Blocks.BAMBOO_CROP, 3),
  sweetBerries("sweet_berries", Ic2Blocks.SWEET_BERRIES_CROP, 3),
  glowBerries("glow_berries", Ic2Blocks.GLOW_BERRIES_CROP, 3),
  crimsonFungus("crimson_fungus", Ic2Blocks.CRIMSON_FUNGUS_CROP, 4),
  warpedFungus("warped_fungus", Ic2Blocks.WARPED_FUNGUS_CROP, 4),
  openEyeblossom("open_eyeblossom", Ic2Blocks.OPEN_EYEBLOSSOM_CROP, 3),
  closedEyeblossom("closed_eyeblossom", Ic2Blocks.CLOSED_EYEBLOSSOM_CROP, 3),
  goldenDandelion("golden_dandelion", Ic2Blocks.GOLDEN_DANDELION_CROP, 3),
  sunflower("sunflower", Ic2Blocks.SUNFLOWER_CROP, 3),
  lilac("lilac", Ic2Blocks.LILAC_CROP, 3),
  peony("peony", Ic2Blocks.PEONY_CROP, 3),
  roseBush("rose_bush", Ic2Blocks.ROSE_BUSH_CROP, 3),
  pinkPetals("pink_petals", Ic2Blocks.PINK_PETALS_CROP, 3),
  wildflowers("wildflowers", Ic2Blocks.WILDFLOWERS_CROP, 3),
  cactusFlower("cactus_flower", Ic2Blocks.CACTUS_FLOWER_CROP, 3),
  shelfMushroom("shelf_mushroom", 3),
  redShrub("red_shrub", 3),
  bush("bush", 3),
  fireflyBush("firefly_bush", 3),
  chorusFlower("chorus_flower", 4),
  vine("vine", 3),
  weepingVines("weeping_vines", 3),
  twistingVines("twisting_vines", 3),
  glowLichen("glow_lichen", 3),
  sporeBlossom("spore_blossom", 3),
  lilyPad("lily_pad", 3),
  kelp("kelp", 3),
  seagrass("seagrass", 3),
  seaPickle("sea_pickle", 3),
  smallDripleaf("small_dripleaf", 3),
  bigDripleaf("big_dripleaf", 3),
  mossBlock("moss_block", 3),
  paleMossBlock("pale_moss_block", 3),
  mossCarpet("moss_carpet", 3),
  paleMossCarpet("pale_moss_carpet", 3),
  paleHangingMoss("pale_hanging_moss", 3),
  hangingRoots("hanging_roots", 3),
  crimsonRoots("crimson_roots", 3),
  warpedRoots("warped_roots", 3),
  netherSprouts("nether_sprouts", 3),
  shortGrass("short_grass", 3),
  tallGrass("tall_grass", 3),
  fern("fern", 3),
  largeFern("large_fern", 3),
  shortDryGrass("short_dry_grass", 3),
  tallDryGrass("tall_dry_grass", 3),
  deadBush("dead_bush", 3),
  leafLitter("leaf_litter", 3),
  tubeCoral("tube_coral", 3),
  tubeCoralFan("tube_coral_fan", 3),
  tubeCoralBlock("tube_coral_block", 3),
  brainCoral("brain_coral", 3),
  brainCoralFan("brain_coral_fan", 3),
  brainCoralBlock("brain_coral_block", 3),
  bubbleCoral("bubble_coral", 3),
  bubbleCoralFan("bubble_coral_fan", 3),
  bubbleCoralBlock("bubble_coral_block", 3),
  fireCoral("fire_coral", 3),
  fireCoralFan("fire_coral_fan", 3),
  fireCoralBlock("fire_coral_block", 3),
  hornCoral("horn_coral", 3),
  hornCoralFan("horn_coral_fan", 3),
  hornCoralBlock("horn_coral_block", 3),
  layeredShelfMushroom("layered_shelf_mushroom", 3),
  fiberBamboo("fiber_bamboo", 3),
  shroomlightFungus("shroomlight_fungus", 3),
  tidalLanternAlgae("tidal_lantern_algae", 3),
  bellChorus("bell_chorus", 5),
  autumnCarpetBush("autumn_carpet_bush", 4);

  private static final Ic2CropType[] values = values();
  private final String owner;
  private final String name;
  private final Block cropBlock;
  private final int maxAge;

  public static java.util.EnumSet<Ic2CropType> gardenTypes() {
    return java.util.EnumSet.range(shelfMushroom, autumnCarpetBush);
  }

  Ic2CropType(String cropName, int maxAge) {
    this(cropName, null, maxAge);
  }

  Ic2CropType(String cropName, Block cropBlock, int maxAge) {
    this.name = cropName;
    this.owner = "ic2";
    this.cropBlock = cropBlock;
    this.maxAge = maxAge;
  }

  Ic2CropType(String cropName, String owner, Block cropBlock, int maxAge) {
    this.name = cropName;
    this.owner = owner;
    this.cropBlock = cropBlock;
    this.maxAge = maxAge;
  }

  public static CropCard getCropCard(Ic2CropType cropType) {
    return Crops.instance.getCropCard(cropType.getOwner(), cropType.getName());
  }

  public static Ic2CropType getCropType(CropCard cropCard) {
    return valueOf(Util.toCamel(cropCard.getId()));
  }

  public String getSerializedName() {
    return this.name;
  }

  @Override
  public String getName() {
    return this.name;
  }

  @Override
  public String getOwner() {
    return this.owner;
  }

  @Override
  public Block getCropBlock() {
    return ordinal() >= shelfMushroom.ordinal() ? Ic2Blocks.GARDEN_CROPS.get(this) : this.cropBlock;
  }

  @Override
  public int getMaxAge() {
    return this.maxAge;
  }
}
