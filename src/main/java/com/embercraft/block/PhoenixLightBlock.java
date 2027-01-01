package com.embercraft.block;

import com.embercraft.event.PhoenixHeartLightHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Invisible light=15 block placed dynamically while a player holds the Phoenix Heart above ground.
 * Automatically removes itself if no valid holder remains nearby.
 */
public class PhoenixLightBlock extends Block {
	public PhoenixLightBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		AABB box = new AABB(pos).inflate(2.5);
		List<Player> players = level.getEntitiesOfClass(Player.class, box);
		for (Player player : players) {
			if (player.isAlive() && !player.isSpectator()
				&& PhoenixHeartLightHandler.isHoldingPhoenixHeart(player)
				&& PhoenixHeartLightHandler.canPlayerIlluminate(level, player)) {
				level.scheduleTick(pos, this, 6);
				return;
			}
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}
}
