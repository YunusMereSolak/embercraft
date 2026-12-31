package com.embercraft.client.model;

import com.embercraft.entity.PhoenixEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Multi-joint Phoenix 3D rig:
 * - Articulated neck + head + hinged lowerBeak (opens on screech & barrage)
 * - 3-segment wings (shoulder -> inner -> outer primary feathers) for realistic wave wingbeats
 * - Articulated talons (tucked in flight, extended when landing/perched)
 * - 3 two-segment flowing tail plumes
 * - Distinct poses: SOARING (with dynamic bank roll), BARRAGE, DIVE_BOMB, CYCLONE,
 *   SEEKING_PERCH, PERCHED (regal folded wings scanning horizon), and 80-tick REBIRTHING.
 */
public class PhoenixModel extends EntityModel<PhoenixEntity> {
	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart lowerBeak;
	private final ModelPart talons;
	private final ModelPart leftShoulder;
	private final ModelPart leftWingInner;
	private final ModelPart leftWingTip;
	private final ModelPart rightShoulder;
	private final ModelPart rightWingInner;
	private final ModelPart rightWingTip;
	private final ModelPart tailCenter;
	private final ModelPart tailCenterTip;
	private final ModelPart tailLeft;
	private final ModelPart tailRight;

	public PhoenixModel(ModelPart root) {
		this.root = root;
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.lowerBeak = this.head.getChild("lower_beak");
		this.talons = this.body.getChild("talons");
		this.leftShoulder = this.body.getChild("left_shoulder");
		this.leftWingInner = this.leftShoulder.getChild("left_wing_inner");
		this.leftWingTip = this.leftWingInner.getChild("left_wing_tip");
		this.rightShoulder = this.body.getChild("right_shoulder");
		this.rightWingInner = this.rightShoulder.getChild("right_wing_inner");
		this.rightWingTip = this.rightWingInner.getChild("right_wing_tip");
		this.tailCenter = this.body.getChild("tail_center");
		this.tailCenterTip = this.tailCenter.getChild("tail_center_tip");
		this.tailLeft = this.body.getChild("tail_left");
		this.tailRight = this.body.getChild("tail_right");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-6.0F, -5.0F, -10.0F, 12.0F, 10.0F, 20.0F),
			PartPose.offset(0.0F, 6.0F, 0.0F));

		// Neck -> Head -> Beak + Crest
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			.texOffs(0, 30).addBox(-3.0F, -3.5F, -6.0F, 6.0F, 6.5F, 7.0F),
			PartPose.offset(0.0F, -1.5F, -9.0F));

		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(26, 30).addBox(-3.8F, -5.2F, -7.5F, 7.6F, 7.0F, 8.5F)
			.texOffs(58, 30).addBox(-1.5F, -2.5F, -12.0F, 3.0F, 2.2F, 5.0F)
			.texOffs(74, 30).addBox(-2.0F, -11.5F, -3.5F, 4.0F, 7.0F, 2.0F)
			.texOffs(86, 30).addBox(-1.0F, -13.5F, 0.2F, 2.0F, 8.0F, 2.0F),
			PartPose.offset(0.0F, -1.0F, -5.0F));

		head.addOrReplaceChild("lower_beak", CubeListBuilder.create()
			.texOffs(58, 38).addBox(-1.2F, 0.0F, -4.5F, 2.4F, 1.3F, 4.5F),
			PartPose.offset(0.0F, -0.3F, -7.2F));

		// Articulated talons
		body.addOrReplaceChild("talons", CubeListBuilder.create()
			.texOffs(44, 0).addBox(-4.5F, 0.0F, -1.0F, 2.2F, 7.5F, 2.2F)
			.texOffs(44, 0).addBox(2.3F, 0.0F, -1.0F, 2.2F, 7.5F, 2.2F)
			.texOffs(54, 0).addBox(-5.0F, 7.0F, -3.5F, 3.2F, 1.5F, 4.0F)
			.texOffs(54, 0).addBox(1.8F, 7.0F, -3.5F, 3.2F, 1.5F, 4.0F),
			PartPose.offset(0.0F, 4.5F, 1.0F));

		// Left 3-segment wing
		PartDefinition lShoulder = body.addOrReplaceChild("left_shoulder", CubeListBuilder.create()
			.texOffs(0, 48).addBox(0.0F, -2.0F, -5.0F, 8.0F, 3.2F, 11.0F),
			PartPose.offset(5.5F, -2.0F, -2.5F));
		PartDefinition lInner = lShoulder.addOrReplaceChild("left_wing_inner", CubeListBuilder.create()
			.texOffs(0, 62).addBox(0.0F, -1.5F, -5.5F, 14.0F, 2.2F, 13.0F),
			PartPose.offset(7.5F, 0.0F, 0.0F));
		lInner.addOrReplaceChild("left_wing_tip", CubeListBuilder.create()
			.texOffs(0, 78).addBox(0.0F, -1.0F, -4.5F, 16.0F, 1.4F, 10.5F),
			PartPose.offset(13.5F, 0.0F, 0.5F));

		// Right 3-segment wing
		PartDefinition rShoulder = body.addOrReplaceChild("right_shoulder", CubeListBuilder.create()
			.texOffs(0, 48).mirror().addBox(-8.0F, -2.0F, -5.0F, 8.0F, 3.2F, 11.0F),
			PartPose.offset(-5.5F, -2.0F, -2.5F));
		PartDefinition rInner = rShoulder.addOrReplaceChild("right_wing_inner", CubeListBuilder.create()
			.texOffs(0, 62).mirror().addBox(-14.0F, -1.5F, -5.5F, 14.0F, 2.2F, 13.0F),
			PartPose.offset(-7.5F, 0.0F, 0.0F));
		rInner.addOrReplaceChild("right_wing_tip", CubeListBuilder.create()
			.texOffs(0, 78).mirror().addBox(-16.0F, -1.0F, -4.5F, 16.0F, 1.4F, 10.5F),
			PartPose.offset(-13.5F, 0.0F, 0.5F));

		// 3 flowing tail plumes (center is 2-segment!)
		PartDefinition tc = body.addOrReplaceChild("tail_center", CubeListBuilder.create()
			.texOffs(64, 0).addBox(-2.5F, -1.0F, 0.0F, 5.0F, 1.5F, 14.0F),
			PartPose.offset(0.0F, -1.0F, 10.0F));
		tc.addOrReplaceChild("tail_center_tip", CubeListBuilder.create()
			.texOffs(64, 16).addBox(-2.0F, -0.8F, 0.0F, 4.0F, 1.2F, 13.0F),
			PartPose.offset(0.0F, 0.0F, 13.5F));

		body.addOrReplaceChild("tail_left", CubeListBuilder.create()
			.texOffs(64, 48).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 1.4F, 20.0F),
			PartPose.offsetAndRotation(3.5F, -0.5F, 10.0F, 0.0F, 0.28F, 0.0F));
		body.addOrReplaceChild("tail_right", CubeListBuilder.create()
			.texOffs(64, 48).mirror().addBox(-2.0F, -1.0F, 0.0F, 4.0F, 1.4F, 20.0F),
			PartPose.offsetAndRotation(-3.5F, -0.5F, 10.0F, 0.0F, -0.28F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	public ModelPart root() {
		return this.root;
	}

	private static float smoothstep(float t) {
		float clamped = Mth.clamp(t, 0.0F, 1.0F);
		return clamped * clamped * (3.0F - 2.0F * clamped);
	}

	private void resetPose() {
		this.body.xRot = 0.0F;
		this.body.yRot = 0.0F;
		this.body.zRot = 0.0F;
		this.body.y = 6.0F;
		this.body.z = 0.0F;
		this.neck.xRot = 0.0F;
		this.neck.yRot = 0.0F;
		this.head.xRot = 0.0F;
		this.head.yRot = 0.0F;
		this.lowerBeak.xRot = 0.0F;
		this.talons.xRot = 1.05F; // Tucked sleekly in flight by default
		this.leftShoulder.xRot = 0.0F;
		this.leftShoulder.yRot = 0.0F;
		this.leftShoulder.zRot = 0.0F;
		this.leftWingInner.xRot = 0.0F;
		this.leftWingInner.yRot = 0.0F;
		this.leftWingInner.zRot = 0.0F;
		this.leftWingTip.xRot = 0.0F;
		this.leftWingTip.yRot = 0.0F;
		this.leftWingTip.zRot = 0.0F;
		this.rightShoulder.xRot = 0.0F;
		this.rightShoulder.yRot = 0.0F;
		this.rightShoulder.zRot = 0.0F;
		this.rightWingInner.xRot = 0.0F;
		this.rightWingInner.yRot = 0.0F;
		this.rightWingInner.zRot = 0.0F;
		this.rightWingTip.xRot = 0.0F;
		this.rightWingTip.yRot = 0.0F;
		this.rightWingTip.zRot = 0.0F;
		this.tailCenter.xRot = 0.0F;
		this.tailCenterTip.xRot = 0.0F;
		this.tailLeft.xRot = 0.0F;
		this.tailRight.xRot = 0.0F;
	}

	@Override
	public void setupAnim(PhoenixEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		resetPose();
		this.head.yRot = Mth.clamp(netHeadYaw, -70.0F, 70.0F) * ((float) Math.PI / 180.0F) * 0.45F;
		this.head.xRot = Mth.clamp(headPitch, -55.0F, 55.0F) * ((float) Math.PI / 180.0F) * 0.45F;
		float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);

		// 0. 100-tick Lava Emergence animation (bowed head rises FIRST -> body uncurls -> poised -> parrot screech & takeoff)
		if (entity.isEmerging()) {
			float t = Mth.clamp(entity.getEmergeTicks() + partialTick, 0.0F, 100.0F);
			if (t < 25.0F) {
				float ease = smoothstep(t / 25.0F);
				// Negative body.xRot pitches HEAD (-Z) UP and keeps TAIL (+Z) submerged in lava!
				this.body.xRot = -0.85F;
				this.body.y = Mth.lerp(ease, 13.0F, 11.5F);
				// Positive neck/head xRot gently bows the head forward as it breaks the lava surface
				this.neck.xRot = 0.55F;
				this.head.xRot = 0.25F;
				this.leftShoulder.yRot = -1.50F;
				this.rightShoulder.yRot = 1.50F;
				this.leftShoulder.zRot = -0.05F;
				this.rightShoulder.zRot = 0.05F;
				this.leftWingInner.yRot = -0.05F;
				this.rightWingInner.yRot = 0.05F;
				this.leftWingInner.zRot = -0.05F;
				this.rightWingInner.zRot = 0.05F;
				this.leftWingTip.yRot = -0.02F;
				this.rightWingTip.yRot = 0.02F;
				this.leftWingTip.zRot = -0.05F;
				this.rightWingTip.zRot = 0.05F;
				this.tailCenter.xRot = 0.15F;
				this.tailCenterTip.xRot = 0.05F;
				this.tailLeft.xRot = 0.12F;
				this.tailRight.xRot = 0.12F;
			} else if (t < 55.0F) {
				float ease = smoothstep((t - 25.0F) / 30.0F);
				this.body.xRot = Mth.lerp(ease, -0.85F, -0.25F);
				this.body.y = Mth.lerp(ease, 11.5F, 8.5F);
				this.neck.xRot = Mth.lerp(ease, 0.55F, 0.08F);
				this.head.xRot = Mth.lerp(ease, 0.25F, -0.08F);
				this.leftShoulder.yRot = -1.50F;
				this.rightShoulder.yRot = 1.50F;
				this.leftShoulder.zRot = Mth.lerp(ease, -0.05F, 0.12F);
				this.rightShoulder.zRot = -this.leftShoulder.zRot;
				this.leftWingInner.yRot = -0.05F;
				this.rightWingInner.yRot = 0.05F;
				this.leftWingInner.zRot = -0.05F;
				this.rightWingInner.zRot = 0.05F;
				this.leftWingTip.yRot = -0.02F;
				this.rightWingTip.yRot = 0.02F;
				this.leftWingTip.zRot = -0.05F;
				this.rightWingTip.zRot = 0.05F;
				this.tailCenter.xRot = Mth.lerp(ease, 0.15F, 0.25F);
				this.tailCenterTip.xRot = 0.05F;
				this.tailLeft.xRot = Mth.lerp(ease, 0.12F, 0.22F);
				this.tailRight.xRot = Mth.lerp(ease, 0.12F, 0.22F);
			} else if (t < 80.0F) {
				float ease = smoothstep((t - 55.0F) / 25.0F);
				float sway = Mth.sin((t - 55.0F) * 0.2F) * (1.0F - ease * 0.5F);
				this.body.xRot = -0.25F + sway * 0.04F;
				this.body.y = 8.5F + sway * 0.3F;
				this.neck.xRot = 0.08F;
				this.head.xRot = -0.08F;
				this.leftShoulder.yRot = Mth.lerp(ease, -1.50F, -0.25F);
				this.rightShoulder.yRot = -this.leftShoulder.yRot;
				this.leftShoulder.zRot = Mth.lerp(ease, 0.12F, -0.25F);
				this.rightShoulder.zRot = -this.leftShoulder.zRot;
				this.leftWingInner.yRot = Mth.lerp(ease, -0.05F, 0.0F);
				this.rightWingInner.yRot = -this.leftWingInner.yRot;
				this.leftWingInner.zRot = Mth.lerp(ease, -0.05F, 0.0F);
				this.rightWingInner.zRot = -this.leftWingInner.zRot;
				this.leftWingTip.yRot = Mth.lerp(ease, -0.02F, 0.0F);
				this.rightWingTip.yRot = -this.leftWingTip.yRot;
				this.leftWingTip.zRot = Mth.lerp(ease, -0.05F, 0.0F);
				this.rightWingTip.zRot = -this.leftWingTip.zRot;
				this.lowerBeak.xRot = ease * 0.22F;
				this.tailCenter.xRot = Mth.lerp(ease, 0.25F, 0.12F);
				this.tailCenterTip.xRot = Mth.lerp(ease, 0.05F, 0.02F);
				this.tailLeft.xRot = Mth.lerp(ease, 0.22F, 0.10F);
				this.tailRight.xRot = Mth.lerp(ease, 0.22F, 0.10F);
			} else {
				float p = (t - 80.0F) / 20.0F;
				float ease = smoothstep(p);
				float beat = Mth.sin((t - 80.0F) * 0.65F) * 0.50F;
				this.body.xRot = Mth.lerp(ease, -0.25F, 0.0F);
				this.body.y = Mth.lerp(ease, 8.5F, 6.0F);
				this.neck.xRot = Mth.lerp(ease, 0.08F, -0.10F);
				this.head.xRot = Mth.lerp(ease, -0.08F, -0.04F);
				this.lowerBeak.xRot = Mth.lerp(ease, 0.22F, 0.58F) * (1.0F - p * 0.35F);
				this.leftShoulder.yRot = Mth.lerp(ease, -0.25F, 0.0F);
				this.rightShoulder.yRot = -this.leftShoulder.yRot;
				this.leftShoulder.zRot = -0.25F + beat;
				this.rightShoulder.zRot = 0.25F - beat;
				this.leftWingInner.zRot = beat * 0.5F;
				this.rightWingInner.zRot = -beat * 0.5F;
				this.leftWingTip.zRot = beat * 0.4F;
				this.rightWingTip.zRot = -beat * 0.4F;
				this.tailCenter.xRot = Mth.lerp(ease, 0.12F, -0.06F);
				this.tailCenterTip.xRot = Mth.lerp(ease, 0.02F, 0.0F);
				this.tailLeft.xRot = Mth.lerp(ease, 0.10F, -0.05F);
				this.tailRight.xRot = Mth.lerp(ease, 0.10F, -0.05F);
			}
			return;
		}

		// 1. 80-tick Rebirth from the Ashes animation (C0-continuous fractional tick interpolation)
		if (entity.isRebirthing()) {
			float t = Mth.clamp(entity.getRebirthTicks() + partialTick, 0.0F, 80.0F);
			if (t < 35.0F) {
				float fold = smoothstep(t / 35.0F);
				this.body.xRot = 0.42F * fold;
				this.body.y = 6.0F + 3.5F * fold;
				this.neck.xRot = 0.22F * fold;
				this.leftShoulder.yRot = -0.95F * fold;
				this.rightShoulder.yRot = 0.95F * fold;
				this.leftShoulder.zRot = 0.35F * fold;
				this.rightShoulder.zRot = -0.35F * fold;
				this.leftWingInner.zRot = 0.25F * fold;
				this.rightWingInner.zRot = -0.25F * fold;
				this.leftWingTip.zRot = 0.20F * fold;
				this.rightWingTip.zRot = -0.20F * fold;
				this.body.yRot = t * 0.05F;
				this.tailCenter.xRot = -0.30F * fold;
				this.tailCenterTip.xRot = -0.18F * fold;
				this.tailLeft.xRot = -0.24F * fold;
				this.tailRight.xRot = -0.24F * fold;
			} else if (t < 60.0F) {
				float p = (t - 35.0F) / 25.0F;
				float ease = smoothstep(p);
				float shake = Mth.sin((t - 35.0F) * 2.1F) * 0.08F * ease;
				this.body.xRot = Mth.lerp(ease, 0.42F, 0.0F);
				this.body.y = Mth.lerp(ease, 9.5F, 5.5F);
				this.neck.xRot = Mth.lerp(ease, 0.22F, -0.05F);
				this.leftShoulder.yRot = Mth.lerp(ease, -0.95F, 0.0F);
				this.rightShoulder.yRot = -this.leftShoulder.yRot;
				this.leftShoulder.zRot = Mth.lerp(ease, 0.35F, 0.0F) + shake;
				this.rightShoulder.zRot = -this.leftShoulder.zRot;
				this.leftWingInner.zRot = Mth.lerp(ease, 0.25F, 0.0F) + shake;
				this.rightWingInner.zRot = -this.leftWingInner.zRot;
				this.leftWingTip.zRot = Mth.lerp(ease, 0.20F, 0.0F);
				this.rightWingTip.zRot = -this.leftWingTip.zRot;
				this.body.yRot = 1.75F + (t - 35.0F) * 0.16F;
				this.lowerBeak.xRot = 0.45F * ease;
				this.tailCenter.xRot = Mth.lerp(ease, -0.30F, 0.05F);
				this.tailCenterTip.xRot = Mth.lerp(ease, -0.18F, 0.04F);
				this.tailLeft.xRot = Mth.lerp(ease, -0.24F, 0.04F);
				this.tailRight.xRot = Mth.lerp(ease, -0.24F, 0.04F);
			} else {
				float open = smoothstep((t - 60.0F) / 12.0F);
				float flap = Mth.sin((t - 60.0F) * 0.6F) * 0.18F * open;
				this.body.xRot = -0.32F * open;
				this.body.y = Mth.lerp(open, 5.5F, 3.0F);
				this.neck.xRot = Mth.lerp(open, -0.05F, -0.18F);
				this.body.yRot = 5.75F + (t - 60.0F) * 0.06F;
				this.leftShoulder.zRot = -0.25F * open + flap;
				this.rightShoulder.zRot = 0.25F * open - flap;
				this.leftWingInner.zRot = -0.18F * open;
				this.rightWingInner.zRot = 0.18F * open;
				this.leftWingTip.zRot = -0.15F * open;
				this.rightWingTip.zRot = 0.15F * open;
				this.lowerBeak.xRot = Mth.lerp(open, 0.45F, 0.65F);
				this.tailCenter.xRot = Mth.lerp(open, 0.05F, 0.30F);
				this.tailCenterTip.xRot = Mth.lerp(open, 0.04F, 0.18F);
				this.tailLeft.xRot = Mth.lerp(open, 0.04F, 0.22F);
				this.tailRight.xRot = Mth.lerp(open, 0.04F, 0.22F);
			}
			return;
		}

		int attackState = entity.getAttackState();

		// 2. Regal PERCHED idle animation (talons flush on y=24.0, folded wings & tail cleanly above block)
		if (attackState == PhoenixEntity.ATTACK_PERCHED) {
			float breath = Mth.sin(ageInTicks * 0.08F);
			this.body.xRot = -0.62F;
			this.body.y = 11.25F;
			this.neck.xRot = 0.50F + breath * 0.04F;
			this.head.yRot += Mth.sin(ageInTicks * 0.055F) * 0.32F;
			this.talons.xRot = 0.62F;
			this.leftShoulder.yRot = -1.42F;
			this.rightShoulder.yRot = 1.42F;
			this.leftShoulder.zRot = 0.45F;
			this.rightShoulder.zRot = -0.45F;
			this.leftWingInner.yRot = -0.08F;
			this.rightWingInner.yRot = 0.08F;
			this.leftWingInner.zRot = -0.25F;
			this.rightWingInner.zRot = 0.25F;
			this.leftWingTip.yRot = -0.05F;
			this.rightWingTip.yRot = 0.05F;
			this.leftWingTip.zRot = -0.20F;
			this.rightWingTip.zRot = 0.20F;
			this.tailCenter.xRot = 0.68F + Mth.sin(ageInTicks * 0.1F) * 0.05F;
			this.tailCenterTip.xRot = 0.08F;
			this.tailLeft.xRot = 0.64F;
			this.tailRight.xRot = 0.64F;
			return;
		}

		// 2b. Grounded exhausted resting animation (talons flush on y=24.0, wings & tail cleanly above floor)
		if (attackState == PhoenixEntity.ATTACK_RESTING) {
			float pant = Mth.sin(ageInTicks * 0.28F);
			this.body.xRot = 0.18F + pant * 0.025F;
			this.body.y = 11.45F - Math.max(0.0F, pant) * 0.12F;
			this.neck.xRot = -0.06F + pant * 0.05F;
			this.head.xRot = -0.14F;
			this.lowerBeak.xRot = 0.20F + Math.max(0.0F, pant) * 0.16F;
			this.talons.xRot = -0.45F;
			this.leftShoulder.yRot = -1.42F;
			this.rightShoulder.yRot = 1.42F;
			this.leftShoulder.zRot = 0.18F;
			this.rightShoulder.zRot = -0.18F;
			this.leftWingInner.yRot = -0.05F;
			this.rightWingInner.yRot = 0.05F;
			this.leftWingInner.zRot = -0.05F;
			this.rightWingInner.zRot = 0.05F;
			this.leftWingTip.yRot = -0.05F;
			this.rightWingTip.yRot = 0.05F;
			this.leftWingTip.zRot = -0.05F;
			this.rightWingTip.zRot = 0.05F;
			this.tailCenter.xRot = -0.14F;
			this.tailCenterTip.xRot = 0.04F;
			this.tailLeft.xRot = -0.12F;
			this.tailRight.xRot = -0.12F;
			return;
		}

		// 3. Flying states with dynamic banking roll & 3-segment wave wingbeats
		this.body.y = 6.0F + Mth.sin(ageInTicks * 0.14F) * 1.4F;
		this.body.zRot = entity.getBankAngle();

		if (attackState == PhoenixEntity.ATTACK_DIVE_BOMB) {
			this.body.xRot = 0.68F;
			this.neck.xRot = -0.35F;
			this.lowerBeak.xRot = 0.45F;
			this.leftShoulder.zRot = 0.25F;
			this.rightShoulder.zRot = -0.25F;
			this.leftShoulder.yRot = -0.45F;
			this.rightShoulder.yRot = 0.45F;
			this.leftWingInner.zRot = 0.2F;
			this.rightWingInner.zRot = -0.2F;
			this.leftWingTip.zRot = 0.32F;
			this.rightWingTip.zRot = -0.32F;
		} else if (attackState == PhoenixEntity.ATTACK_CYCLONE) {
			this.body.yRot = ageInTicks * 0.78F;
			this.body.xRot = -0.22F;
			float wave = Mth.sin(ageInTicks * 0.6F);
			this.leftShoulder.zRot = -0.3F + wave * 0.2F;
			this.rightShoulder.zRot = 0.3F - wave * 0.2F;
			this.leftWingInner.zRot = -0.2F;
			this.rightWingInner.zRot = 0.2F;
			this.leftWingTip.zRot = -0.15F;
			this.rightWingTip.zRot = 0.15F;
		} else if (attackState == PhoenixEntity.ATTACK_FEATHER_BARRAGE) {
			float fast = Mth.sin(ageInTicks * 0.68F);
			this.body.xRot = -0.16F;
			this.neck.xRot = -0.15F;
			this.lowerBeak.xRot = 0.55F;
			this.leftShoulder.zRot = fast * 0.55F;
			this.rightShoulder.zRot = -fast * 0.55F;
			this.leftWingInner.zRot = Mth.sin(ageInTicks * 0.68F - 0.5F) * 0.4F;
			this.rightWingInner.zRot = -Mth.sin(ageInTicks * 0.68F - 0.5F) * 0.4F;
			this.leftWingTip.zRot = fast * 0.3F;
			this.rightWingTip.zRot = -fast * 0.3F;
		} else if (attackState == PhoenixEntity.ATTACK_DESCENDING_REST) {
			// Tired slow wingbeats descending to rest on the ground
			this.body.xRot = 0.12F;
			this.neck.xRot = 0.18F;
			this.talons.xRot = 0.10F;
			float tired = Mth.sin(ageInTicks * 0.13F) * 0.25F;
			this.leftShoulder.zRot = -0.10F + tired;
			this.rightShoulder.zRot = 0.10F - tired;
			this.leftWingInner.zRot = tired * 0.5F;
			this.rightWingInner.zRot = -tired * 0.5F;
			this.leftWingTip.zRot = 0.18F;
			this.rightWingTip.zRot = -0.18F;
		} else if (attackState == PhoenixEntity.ATTACK_SEEKING_PERCH) {
			// Descending glide with extended talons ready to land
			this.body.xRot = -0.22F;
			this.talons.xRot = 0.15F;
			float glide = Mth.sin(ageInTicks * 0.18F) * 0.18F;
			this.leftShoulder.zRot = -0.22F + glide;
			this.rightShoulder.zRot = 0.22F - glide;
			this.leftWingInner.zRot = 0.08F;
			this.rightWingInner.zRot = -0.08F;
			this.leftWingTip.zRot = 0.12F;
			this.rightWingTip.zRot = -0.12F;
		} else {
			// Majestic soaring 3-segment wave flap
			float flapSpeed = entity.isReborn() ? 0.30F : 0.23F;
			this.body.xRot = Mth.sin(ageInTicks * 0.09F) * 0.08F;
			this.leftShoulder.zRot = Mth.sin(ageInTicks * flapSpeed) * 0.42F;
			this.rightShoulder.zRot = -Mth.sin(ageInTicks * flapSpeed) * 0.42F;
			this.leftWingInner.zRot = Mth.sin(ageInTicks * flapSpeed - 0.55F) * 0.38F;
			this.rightWingInner.zRot = -Mth.sin(ageInTicks * flapSpeed - 0.55F) * 0.38F;
			this.leftWingTip.zRot = Mth.sin(ageInTicks * flapSpeed - 1.15F) * 0.35F;
			this.rightWingTip.zRot = -Mth.sin(ageInTicks * flapSpeed - 1.15F) * 0.35F;
		}

		// Graceful 2-segment flowing tail plume wave
		this.tailCenter.xRot = Mth.sin(ageInTicks * 0.18F) * 0.15F - 0.06F;
		this.tailCenterTip.xRot = Mth.sin(ageInTicks * 0.18F - 0.75F) * 0.18F;
		this.tailLeft.xRot = Mth.sin(ageInTicks * 0.18F - 0.5F) * 0.14F - 0.05F;
		this.tailRight.xRot = Mth.sin(ageInTicks * 0.18F - 0.5F) * 0.14F - 0.05F;
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
