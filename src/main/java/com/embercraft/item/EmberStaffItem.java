package com.embercraft.item;

import com.embercraft.event.SoulfireHandler;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class EmberStaffItem extends Item {
	public EmberStaffItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
		return repair.is(ModItems.EMBER_CRYSTAL) || super.isValidRepairItem(toRepair, repair);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}

		if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
			boolean soulfire = SoulfireHandler.isSoulfireInfused(stack);
			if (player.isShiftKeyDown()) {
				castRingOfFire(serverLevel, player, soulfire);
				player.getCooldowns().addCooldown(this, FireMechanics.RING_OF_FIRE_COOLDOWN_TICKS);
				stack.hurtAndBreak(3, player, LivingEntity.getSlotForHand(hand));
			} else {
				castFireball(serverLevel, player, soulfire);
				player.getCooldowns().addCooldown(this, FireMechanics.FIREBALL_COOLDOWN_TICKS);
				stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
			}
		}

		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	public static SmallFireball castFireball(ServerLevel level, Player player) {
		return castFireball(level, player, false);
	}

	public static SmallFireball castFireball(ServerLevel level, Player player, boolean soulfire) {
		Vec3 look = player.getLookAngle().normalize();
		Vec3 spawnPos = player.getEyePosition().add(look.scale(0.8));

		SmallFireball fireball = new SmallFireball(level, player, look) {
			@Override
			public void tick() {
				super.tick();
				if (soulfire && this.level() instanceof ServerLevel sl && this.isAlive()) {
					sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
				}
			}

			@Override
			protected void onHitEntity(net.minecraft.world.phys.EntityHitResult result) {
				if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
					if (result.getEntity() instanceof LivingEntity target && CombatSafety.canHarmTarget(player, target)) {
						target.setLastHurtByPlayer(player);
						if (soulfire) {
							SoulfireHandler.applySoulBurn(sl, target, player);
							target.hurt(sl.damageSources().indirectMagic(player, player), 5.0F);
						} else {
							target.igniteForSeconds(4.0F);
							target.hurt(sl.damageSources().fireball(this, player), 5.0F);
						}
					}
					this.discard();
				}
			}

			@Override
			protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
				if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
					sl.sendParticles(soulfire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
						this.getX(), this.getY(), this.getZ(), 8, 0.15, 0.15, 0.15, 0.04);
					this.discard();
				}
			}
		};
		fireball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
		level.addFreshEntity(fireball);

		level.playSound(null, player.getX(), player.getY(), player.getZ(),
			soulfire ? ModSounds.SOULFIRE_BURN : SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 1.0F);
		level.sendParticles(soulfire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, spawnPos.x, spawnPos.y, spawnPos.z, 6, 0.1, 0.1, 0.1, 0.05);
		return fireball;
	}

	public static int castRingOfFire(ServerLevel level, Player player) {
		return castRingOfFire(level, player, false);
	}

	public static int castRingOfFire(ServerLevel level, Player player, boolean soulfire) {
		Vec3 origin = player.position();
		double radius = FireMechanics.RING_OF_FIRE_RADIUS;
		AABB box = player.getBoundingBox().inflate(radius, 2.5, radius);

		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e -> CombatSafety.canHarmTarget(player, e));
		int affected = 0;
		for (LivingEntity target : targets) {
			if (target.position().distanceToSqr(origin) <= radius * radius) {
				target.igniteForSeconds(soulfire ? FireMechanics.RING_OF_FIRE_IGNITE_SECONDS * 0.75F : FireMechanics.RING_OF_FIRE_IGNITE_SECONDS);
				if (soulfire) {
					target.hurt(level.damageSources().indirectMagic(player, player), 4.0F);
					SoulfireHandler.applySoulBurn(level, target, player);
				} else {
					target.hurt(level.damageSources().playerAttack(player), FireMechanics.RING_OF_FIRE_DAMAGE);
				}
				Vec3 push = FireMechanics.computeRadialKnockback(origin, target.position(), FireMechanics.RING_OF_FIRE_KNOCKBACK);
				target.push(push.x, push.y, push.z);
				target.hurtMarked = true;
				affected++;
			}
		}

		if (soulfire) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SOULFIRE_BURN, SoundSource.PLAYERS, 1.1F, 0.9F);
		} else {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.1F, 0.85F);
		}
		for (int i = 0; i < 28; i++) {
			double angle = (Math.PI * 2.0 * i) / 28.0;
			double px = origin.x + Math.cos(angle) * 2.2;
			double pz = origin.z + Math.sin(angle) * 2.2;
			level.sendParticles(soulfire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, px, origin.y + 0.4, pz, 2, 0.1, 0.1, 0.1, 0.1);
		}
		return affected;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		if (SoulfireHandler.isSoulfireInfused(stack)) {
			tooltipComponents.add(Component.translatable("tooltip.embercraft.soulfire_infused").withStyle(ChatFormatting.AQUA));
		}
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_staff.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_staff.2").withStyle(ChatFormatting.RED));
	}
}
