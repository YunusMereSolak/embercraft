package com.embercraft.block;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.entity.EmberSovereignEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.event.EmberArmorHandler;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class EmberBrazierBlock extends Block implements EntityBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public EmberBrazierBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(LIT, true));
	}

	public static int getLightLevel(BlockState state) {
		return FireMechanics.computeBrazierLightLevel(state.getValue(LIT));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide && state.getValue(LIT) && level instanceof ServerLevel sl) {
			tryUnlockAshenSanctum(sl, pos, placer instanceof ServerPlayer sp ? sp : null);
		}
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EmberBrazierBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide || type != ModBlockEntities.EMBER_BRAZIER) {
			return null;
		}
		return (lvl, pos, st, be) -> EmberBrazierBlockEntity.serverTick(lvl, pos, st, (EmberBrazierBlockEntity) be);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return state.getValue(LIT) ? 15 : 0;
	}

	@Override
	protected ItemInteractionResult useItemOn(
		ItemStack stack,
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		InteractionHand hand,
		BlockHitResult hitResult
	) {
		boolean lit = state.getValue(LIT);

		if (!lit) {
			if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE) || stack.is(ModItems.EMBER_CRYSTAL)) {
				if (!level.isClientSide) {
					level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
					level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
					if (level instanceof ServerLevel sl) {
						tryUnlockAshenSanctum(sl, pos, player instanceof ServerPlayer sp ? sp : null);
					}
					if (stack.is(Items.FLINT_AND_STEEL)) {
						stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
					} else if (!player.getAbilities().instabuild) {
						stack.shrink(1);
					}
				}
				return ItemInteractionResult.sidedSuccess(level.isClientSide);
			}
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}

		// Lit brazier catalyst interactions
		if (stack.is(ModItems.EMBER_CRYSTAL)) {
			if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
				BlockState below = serverLevel.getBlockState(pos.below());
				if (below.is(net.minecraft.world.level.block.Blocks.SOUL_SAND)
					|| below.is(net.minecraft.world.level.block.Blocks.SOUL_SOIL)) {
					// Soulfire ritual -> drop a Soul Ember!
					popResource(serverLevel, pos.above(), new ItemStack(ModItems.SOUL_EMBER, 1));
					serverLevel.playSound(null, pos, ModSounds.SOULFIRE_INFUSE, SoundSource.BLOCKS, 1.1F, 1.0F);
					serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 22, 0.35, 0.4, 0.35, 0.06);
					if (player instanceof ServerPlayer serverPlayer) {
						ModCriteria.trigger(serverPlayer, ModCriteria.EVENT_SOULFIRE_INFUSE);
					}
				} else {
					triggerSolarFlare(serverLevel, pos);
					if (player instanceof ServerPlayer serverPlayer) {
						ModCriteria.trigger(serverPlayer, ModCriteria.EVENT_SOLAR_FLARE);
					}
				}
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (stack.is(Items.GLOWSTONE_DUST)) {
			if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
				triggerRadiantPulse(serverLevel, pos);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (stack.is(Items.SOUL_SAND) || stack.is(Items.SOUL_SOIL)) {
			if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
				triggerSoulSurge(serverLevel, pos);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (stack.is(ModItems.EMBER_CORE)) {
			if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
				if (summonEmberSovereign(serverLevel, pos, player) != null && !player.getAbilities().instabuild) {
					stack.shrink(1);
				}
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (stack.is(Items.WATER_BUCKET) || stack.is(ItemTags.SHOVELS)) {
			extinguish(level, pos, state);
			if (!level.isClientSide && stack.is(ItemTags.SHOVELS)) {
				stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	protected InteractionResult useWithoutItem(
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		BlockHitResult hitResult
	) {
		if (state.getValue(LIT) && player.isShiftKeyDown()) {
			extinguish(level, pos, state);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	public static void extinguish(Level level, BlockPos pos, BlockState state) {
		if (!level.isClientSide) {
			level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
			if (level instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					ParticleTypes.LARGE_SMOKE,
					pos.getX() + 0.5,
					pos.getY() + 1.1,
					pos.getZ() + 0.5,
					10,
					0.25,
					0.2,
					0.25,
					0.02
				);
			}
		}
	}

	public static void triggerSolarFlare(ServerLevel level, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		double radius = FireMechanics.BRAZIER_FLARE_RADIUS;
		AABB area = new AABB(
			center.x - radius, center.y - 2.0, center.z - radius,
			center.x + radius, center.y + 4.0, center.z + radius
		);

		List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive);
		for (LivingEntity entity : entities) {
			if (entity instanceof Player nearbyPlayer && !nearbyPlayer.isSpectator()) {
				nearbyPlayer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FireMechanics.BRAZIER_FIRE_RESIST_TICKS, 0));
				nearbyPlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, FireMechanics.BRAZIER_REGEN_TICKS, 0));
			} else if (entity instanceof Enemy) {
				entity.igniteForSeconds(FireMechanics.BRAZIER_FLARE_IGNITE_SECONDS);
				entity.hurt(level.damageSources().onFire(), FireMechanics.BRAZIER_FLARE_DAMAGE);
			}
		}

		level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1.2F, 0.9F);
		for (int i = 0; i < 32; i++) {
			double angle = (Math.PI * 2.0 * i) / 32.0;
			double px = center.x + Math.cos(angle) * 2.5;
			double pz = center.z + Math.sin(angle) * 2.5;
			level.sendParticles(ParticleTypes.FLAME, px, pos.getY() + 1.1, pz, 2, 0.1, 0.1, 0.1, 0.08);
		}
		level.sendParticles(ParticleTypes.LAVA, center.x, pos.getY() + 1.2, center.z, 12, 0.4, 0.3, 0.4, 0.05);
	}

	public static int triggerRadiantPulse(ServerLevel level, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		double radius = FireMechanics.BRAZIER_RADIANT_RADIUS;
		AABB area = new AABB(
			center.x - radius, center.y - 2.5, center.z - radius,
			center.x + radius, center.y + 4.5, center.z + radius
		);

		int affected = 0;
		List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area, e -> e instanceof Enemy && e.isAlive());
		for (LivingEntity entity : entities) {
			entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
			entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
			if (entity.getType().is(EntityTypeTags.UNDEAD)) {
				entity.hurt(level.damageSources().magic(), FireMechanics.BRAZIER_RADIANT_UNDEAD_DAMAGE);
				entity.igniteForSeconds(4.0F);
			}
			affected++;
		}

		level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4F, 1.3F);
		level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
		for (int i = 0; i < 36; i++) {
			double angle = (Math.PI * 2.0 * i) / 36.0;
			double px = center.x + Math.cos(angle) * 3.0;
			double pz = center.z + Math.sin(angle) * 3.0;
			level.sendParticles(ParticleTypes.END_ROD, px, pos.getY() + 1.2, pz, 2, 0.1, 0.25, 0.1, 0.05);
		}
		level.sendParticles(ParticleTypes.GLOW, center.x, pos.getY() + 1.4, center.z, 20, 0.8, 0.6, 0.8, 0.08);
		return affected;
	}

	public static int triggerSoulSurge(ServerLevel level, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		double radius = FireMechanics.BRAZIER_SOUL_RADIUS;
		AABB area = new AABB(
			center.x - radius, center.y - 2.0, center.z - radius,
			center.x + radius, center.y + 4.0, center.z + radius
		);

		int affected = 0;
		List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area, e -> e instanceof Enemy && e.isAlive());
		for (LivingEntity entity : entities) {
			entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
			entity.hurt(level.damageSources().magic(), FireMechanics.BRAZIER_SOUL_DAMAGE);
			entity.igniteForSeconds(3.0F);
			Vec3 push = FireMechanics.computeRadialKnockback(center, entity.position(), 0.9);
			entity.push(push.x, push.y, push.z);
			entity.hurtMarked = true;
			affected++;
		}

		level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.3F, 0.8F);
		level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.7F);
		for (int i = 0; i < 36; i++) {
			double angle = (Math.PI * 2.0 * i) / 36.0;
			double px = center.x + Math.cos(angle) * 2.8;
			double pz = center.z + Math.sin(angle) * 2.8;
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, pos.getY() + 1.1, pz, 2, 0.1, 0.15, 0.1, 0.08);
		}
		return affected;
	}

	public static EmberSovereignEntity summonEmberSovereign(ServerLevel level, BlockPos pos, @Nullable Player summoner) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return null;
		}
		EmberSovereignEntity boss = ModEntities.EMBER_SOVEREIGN.create(level);
		if (boss == null) {
			return null;
		}
		Vec3 spawnPos = Vec3.atBottomCenterOf(pos.above());
		boss.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, summoner != null ? summoner.getYRot() + 180.0F : 0.0F, 0.0F);
		if (!level.noCollision(boss)) {
			outer:
			for (int radius = 1; radius <= 2; radius++) {
				for (int dx = -radius; dx <= radius; dx++) {
					for (int dz = -radius; dz <= radius; dz++) {
						if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
							continue;
						}
						Vec3 alt = Vec3.atBottomCenterOf(pos.offset(dx, 1, dz));
						boss.moveTo(alt.x, alt.y, alt.z, boss.getYRot(), 0.0F);
						if (level.noCollision(boss)) {
							spawnPos = alt;
							break outer;
						}
					}
				}
			}
			if (!level.noCollision(boss)) {
				boss.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, boss.getYRot(), 0.0F);
			}
		}
		if (!level.addFreshEntity(boss)) {
			return null;
		}

		level.playSound(null, pos, ModSounds.EMBER_SOVEREIGN_ROAR, SoundSource.HOSTILE, 1.3F, 0.9F);
		level.playSound(null, pos, ModSounds.EMBER_SOVEREIGN_SLAM, SoundSource.HOSTILE, 1.1F, 0.85F);
		for (int y = 0; y < 8; y++) {
			level.sendParticles(ParticleTypes.FLAME, spawnPos.x, spawnPos.y + y * 0.5, spawnPos.z, 12, 0.5, 0.2, 0.5, 0.06);
		}
		level.sendParticles(ParticleTypes.LAVA, spawnPos.x, spawnPos.y + 1.2, spawnPos.z, 24, 0.6, 0.6, 0.6, 0.1);
		return boss;
	}

	/**
	 * Checks whether lighting this brazier completes an Ashen Sanctum 4-brazier ring (+-2, +-2 around a vault).
	 * If all 4 are lit, breaks the chiseled vault seal around the treasure chest.
	 */
	public static boolean tryUnlockAshenSanctum(ServerLevel level, BlockPos litPos, @Nullable ServerPlayer actor) {
		int[][] offsets = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
		for (int[] off : offsets) {
			BlockPos vaultCenter = litPos.offset(-off[0], 0, -off[1]);
			boolean allLit = true;
			for (int[] c : offsets) {
				BlockPos bp = vaultCenter.offset(c[0], 0, c[1]);
				BlockState bs = level.getBlockState(bp);
				if (!bs.is(ModBlocks.EMBER_BRAZIER) || !bs.getValue(LIT)) {
					allLit = false;
					break;
				}
			}
			if (!allLit) continue;
			BlockPos[] sealPositions = {
				vaultCenter.above(),
				vaultCenter.north(),
				vaultCenter.south(),
				vaultCenter.east(),
				vaultCenter.west()
			};
			int removed = 0;
			for (BlockPos sp : sealPositions) {
				if (level.getBlockState(sp).is(ModBlocks.CHISELED_SANCTUM_BRICKS)) {
					level.setBlock(sp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
					level.sendParticles(ParticleTypes.FLAME, sp.getX() + 0.5, sp.getY() + 0.5, sp.getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.08);
					removed++;
				}
			}
			if (removed > 0) {
				level.playSound(null, vaultCenter, ModSounds.SANCTUM_UNLOCK, SoundSource.BLOCKS, 1.4F, 1.0F);
				AABB notifyBox = new AABB(vaultCenter).inflate(12.0);
				List<ServerPlayer> nearby = level.getEntitiesOfClass(ServerPlayer.class, notifyBox, p -> p.isAlive() && !p.isSpectator());
				for (ServerPlayer sp : nearby) {
					ModCriteria.trigger(sp, ModCriteria.EVENT_ASHEN_SANCTUM);
				}
				if (actor != null && !nearby.contains(actor)) {
					ModCriteria.trigger(actor, ModCriteria.EVENT_ASHEN_SANCTUM);
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		if (!level.isClientSide && state.getValue(LIT) && !entity.isSteppingCarefully()
			&& entity instanceof LivingEntity && !(entity instanceof ArmorStand)
			&& !(entity instanceof Player p && (p.isCreative() || p.isSpectator()))
			&& !entity.fireImmune() && !EmberArmorHandler.hasAnyEmberArmor(entity)) {
			entity.igniteForSeconds(2.0F);
		}
		super.stepOn(level, pos, state, entity);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4;
		double y = pos.getY() + 1.05;
		double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4;
		level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.04, 0.0);
		if (random.nextInt(2) == 0) {
			level.addParticle(ParticleTypes.SMOKE, x, y + 0.1, z, 0.0, 0.05, 0.0);
		}
		if (random.nextInt(12) == 0) {
			level.playLocalSound(
				pos.getX() + 0.5,
				pos.getY() + 0.5,
				pos.getZ() + 0.5,
				SoundEvents.CAMPFIRE_CRACKLE,
				SoundSource.BLOCKS,
				0.5F + random.nextFloat() * 0.3F,
				random.nextFloat() * 0.4F + 0.8F,
				false
			);
		}
	}
}
