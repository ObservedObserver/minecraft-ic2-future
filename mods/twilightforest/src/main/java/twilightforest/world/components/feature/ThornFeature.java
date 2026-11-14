package twilightforest.world.components.feature;

import twilightforest.world.components.feature.runtime.ConfiguredFeatureBase;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import twilightforest.world.components.feature.runtime.FeaturePlacementContext;
import twilightforest.init.TFBlocks;
import twilightforest.init.TFStructures;
import twilightforest.util.WorldUtil;
import twilightforest.world.components.feature.config.ThornsConfig;

import java.util.HashMap;
import java.util.function.Predicate;

public class ThornFeature extends ConfiguredFeatureBase<ThornsConfig> {
	public ThornFeature(Codec<ThornsConfig> config) {
		super(config);
	}

	@Override
	public boolean place(FeaturePlacementContext<ThornsConfig> ctx) {
		WorldGenLevel world = ctx.level();
		BlockPos pos = ctx.origin();
		RandomSource rand = ctx.random();


		// make a 3-5 long stack going up
		int nextLength = 2 + rand.nextInt(4);
		int maxLength = 2 + rand.nextInt(4) + rand.nextInt(4) + rand.nextInt(4);

		placeThorns(world, rand, pos, nextLength, Direction.UP, maxLength, pos, ctx.config(), true, castleClearance(world));

		return true;
	}

	private static Predicate<BlockPos> castleClearance(WorldGenLevel world) {
		if (!(world instanceof WorldGenRegion region)) return pos -> true;
		var castle = world.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(TFStructures.FINAL_CASTLE);
		if (castle == null) return pos -> true;
		var clearChunks = new HashMap<ChunkPos, Boolean>();
		// A neighboring chunk can grow thorns before the castle places its stairs or supports.
		// Reserve the horizontal footprint, including supports that extend below a piece.
		return pos -> region.isWithinWriteZone(pos) && clearChunks.computeIfAbsent(ChunkPos.containing(pos), chunk ->
			isOutsideCastle(region, chunk, castle));
	}

	private static boolean isOutsideCastle(WorldGenRegion region, ChunkPos chunk, Structure castle) {
		for (long reference : region.getChunk(chunk.x(), chunk.z()).getReferencesForStructure(castle)) {
			ChunkPos startChunk = ChunkPos.unpack(reference);
			// A reference from an adjacent chunk can extend past this generation region.
			if (!region.hasChunk(startChunk.x(), startChunk.z())) return false;
			var start = region.getChunk(startChunk.x(), startChunk.z(), ChunkStatus.STRUCTURE_STARTS)
				.getStartForStructure(castle);
			if (start != null && start.isValid() && start.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().intersects(
				chunk.getMinBlockX(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ()))) return false;
		}
		return true;
	}

	private void placeThorns(WorldGenLevel world, RandomSource rand, BlockPos pos, int length, Direction dir, int maxLength, BlockPos oPos, ThornsConfig config, boolean avoidGiantCloud, Predicate<BlockPos> castleClearance) {
		boolean complete = false;
		for (int i = 0; i < length; i++) {
			BlockPos dPos = pos.relative(dir, i);

			// Makes it avoid the troll clouds
			if (castleClearance.test(dPos) && (!avoidGiantCloud || checkIsUnderCloud(world, pos, dPos))) {
				if (Math.abs(dPos.getX() - oPos.getX()) < config.maxSpread() && Math.abs(dPos.getZ() - oPos.getZ()) < config.maxSpread() && canPlaceThorns(world, dPos)) {
					world.setBlock(dPos, TFBlocks.BROWN_THORNS.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, dir.getAxis()), Block.UPDATE_CLIENTS);
					world.getChunk(dPos).markPosForPostProcessing(dPos);

					// did we make it to the end?
					if (i == length - 1) {
						complete = true;
						// maybe a leaf?  or a rose?
						if (rand.nextInt(config.chanceOfLeaf()) == 0 && castleClearance.test(dPos.relative(dir)) && world.isEmptyBlock(dPos.relative(dir))) {
							if (rand.nextInt(config.chanceLeafIsRose()) > 0) {
								// leaf
								world.setBlock(dPos.relative(dir), TFBlocks.THORN_LEAVES.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1), Block.UPDATE_ALL);
							} else {
								// rose
								world.setBlock(dPos.relative(dir), TFBlocks.THORN_ROSE.get().defaultBlockState().setValue(DirectionalBlock.FACING, dir), Block.UPDATE_ALL);
							}
						}
					}
				} else {
					break;
				}
			} else {
				break;
			}
		}

		// add another off the end
		if (complete && maxLength > 1) {

			Direction nextDir = Direction.getRandom(rand);

			BlockPos nextPos = pos.relative(dir, length - 1).relative(nextDir);
			int nextLength = 1 + rand.nextInt(maxLength);

			this.placeThorns(world, rand, nextPos, nextLength, nextDir, maxLength - 1, oPos, config, false, castleClearance);
		}

		// maybe another branch off the middle
		if (complete && length > 3 && rand.nextInt(config.chanceOfBranch()) == 0) {

			int middle = rand.nextInt(length);

			Direction nextDir = Direction.getRandom(rand);

			BlockPos nextPos = pos.relative(dir, middle).relative(nextDir);
			int nextLength = 1 + rand.nextInt(maxLength);

			this.placeThorns(world, rand, nextPos, nextLength, nextDir, maxLength - 1, oPos, config, false, castleClearance);
		}

		// maybe a leaf
		if (complete && length > 3 && rand.nextInt(config.chanceOfLeaf()) == 0) {

			int middle = rand.nextInt(length);

			Direction nextDir = Direction.getRandom(rand);

			BlockPos nextPos = pos.relative(dir, middle).relative(nextDir);

			if (castleClearance.test(nextPos) && world.isEmptyBlock(nextPos)) {
				world.setBlock(nextPos, TFBlocks.THORN_LEAVES.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1), Block.UPDATE_ALL/*.with(LeavesBlock.CHECK_DECAY, false)*/);
			}
		}
	}

	private static boolean checkIsUnderCloud(WorldGenLevel world, BlockPos pos, BlockPos dPos) {
		return world.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
			&& Math.max(dPos.getY(), world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dPos.getX(), dPos.getZ())) <= WorldUtil.getGeneratorSeaLevel(world) + 150;
	}

	private boolean canPlaceThorns(LevelAccessor world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		return state.isAir()
			|| state.is(BlockTags.LEAVES);
	}
}
