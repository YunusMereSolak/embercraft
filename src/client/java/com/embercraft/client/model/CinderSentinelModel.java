package com.embercraft.client.model;

import com.embercraft.entity.CinderSentinelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Articulated Cinder Sentinel model with 2-joint arms, shoulder pauldrons,
 * breathing torso, melee cleave & shoot recoil animations, and reactive orbiting shield plates.
 */
public class CinderSentinelModel extends EntityModel<CinderSentinelEntity> {
	private final ModelPart root;
	private final ModelPart torso;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart rightForearm;
	private final ModelPart leftArm;
	private final ModelPart leftForearm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart shieldRing;

	public CinderSentinelModel(ModelPart root) {
		this.root = root;
		this.torso = root.getChild("torso");
		this.head = this.torso.getChild("head");
		this.rightArm = this.torso.getChild("right_arm");
		this.rightForearm = this.rightArm.getChild("right_forearm");
		this.leftArm = this.torso.getChild("left_arm");
		this.leftForearm = this.leftArm.getChild("left_forearm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
		this.shieldRing = root.getChild("shield_ring");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
			.texOffs(0, 16).addBox(-5.0F, -13.0F, -3.5F, 10.0F, 13.0F, 7.0F),
			PartPose.offset(0.0F, 11.0F, 0.0F));

		torso.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F)),
			PartPose.offset(0.0F, -13.0F, 0.0F));

		PartDefinition rArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
			.texOffs(34, 16).addBox(-4.0F, -1.5F, -2.5F, 4.5F, 6.5F, 5.0F)
			.texOffs(32, 0).addBox(-4.5F, -2.5F, -3.0F, 5.5F, 3.0F, 6.0F),
			PartPose.offset(-5.2F, -11.5F, 0.0F));
		rArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
			.texOffs(34, 28).addBox(-2.0F, 0.0F, -2.2F, 4.0F, 7.5F, 4.4F),
			PartPose.offset(-1.7F, 5.0F, 0.0F));

		PartDefinition lArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
			.texOffs(34, 16).mirror().addBox(-0.5F, -1.5F, -2.5F, 4.5F, 6.5F, 5.0F)
			.texOffs(32, 0).mirror().addBox(-1.0F, -2.5F, -3.0F, 5.5F, 3.0F, 6.0F),
			PartPose.offset(5.2F, -11.5F, 0.0F));
		lArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
			.texOffs(34, 28).mirror().addBox(-2.0F, 0.0F, -2.2F, 4.0F, 7.5F, 4.4F),
			PartPose.offset(1.7F, 5.0F, 0.0F));

		root.addOrReplaceChild("right_leg", CubeListBuilder.create()
			.texOffs(0, 36).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 13.0F, 4.4F),
			PartPose.offset(-2.6F, 11.0F, 0.0F));

		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
			.texOffs(0, 36).mirror().addBox(-2.2F, 0.0F, -2.2F, 4.4F, 13.0F, 4.4F),
			PartPose.offset(2.6F, 11.0F, 0.0F));

		PartDefinition ring = root.addOrReplaceChild("shield_ring", CubeListBuilder.create(), PartPose.offset(0.0F, 4.5F, 0.0F));
		for (int i = 0; i < 4; i++) {
			float angle = i * (Mth.PI / 2.0F);
			ring.addOrReplaceChild("plate_" + i, CubeListBuilder.create()
				.texOffs(32, 42).addBox(-2.5F, -4.5F, -1.0F, 5.0F, 9.0F, 2.0F),
				PartPose.offsetAndRotation(Mth.cos(angle) * 11.0F, 0.0F, Mth.sin(angle) * 11.0F, 0.0F, -angle + Mth.PI / 2.0F, 0.0F));
		}

		return LayerDefinition.create(mesh, 64, 64);
	}

	public ModelPart root() {
		return this.root;
	}

	private void resetPose() {
		this.torso.y = 11.0F;
		this.torso.xRot = 0.0F;
		this.torso.yRot = 0.0F;
		this.head.xRot = 0.0F;
		this.head.yRot = 0.0F;
		this.rightArm.xRot = 0.0F;
		this.rightArm.zRot = 0.08F;
		this.leftArm.xRot = 0.0F;
		this.leftArm.zRot = -0.08F;
		this.rightForearm.xRot = -0.25F;
		this.leftForearm.xRot = -0.25F;
		this.rightLeg.xRot = 0.0F;
		this.leftLeg.xRot = 0.0F;
		this.shieldRing.y = 4.5F;
		this.shieldRing.xRot = 0.0F;
		this.shieldRing.yRot = 0.0F;
	}

	@Override
	public void setupAnim(CinderSentinelEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		resetPose();
		this.head.yRot = Mth.clamp(netHeadYaw, -70.0F, 70.0F) * ((float) Math.PI / 180.0F);
		this.head.xRot = Mth.clamp(headPitch, -55.0F, 55.0F) * ((float) Math.PI / 180.0F);

		float breathe = Mth.sin(ageInTicks * 0.1F) * 0.35F;
		this.torso.y = 11.0F + breathe;
		this.torso.yRot = Mth.sin(limbSwing * 0.6662F) * 0.12F * limbSwingAmount;
		this.torso.xRot = limbSwingAmount * 0.08F;

		// Walk cycle with elbow bend
		this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 0.95F * limbSwingAmount;
		this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 0.95F * limbSwingAmount;
		this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 0.9F * limbSwingAmount;
		this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 0.9F * limbSwingAmount;
		this.rightArm.zRot = 0.08F + Mth.cos(ageInTicks * 0.08F) * 0.04F;
		this.leftArm.zRot = -0.08F - Mth.cos(ageInTicks * 0.08F) * 0.04F;
		this.rightForearm.xRot = -0.25F - limbSwingAmount * 0.2F;
		this.leftForearm.xRot = -0.25F - limbSwingAmount * 0.2F;

		int state = entity.getAnimState();
		int animT = entity.getAnimTicks();
		if (state == CinderSentinelEntity.ANIM_MELEE && animT > 0) {
			float p = Mth.sin((animT / 14.0F) * Mth.PI);
			this.torso.yRot = -0.35F * p;
			this.rightArm.xRot = -1.9F * p;
			this.rightForearm.xRot = -0.55F * p;
			this.leftArm.xRot = -0.8F * p;
		} else if (state == CinderSentinelEntity.ANIM_SHOOT && animT > 0) {
			float p = Mth.sin((animT / 16.0F) * Mth.PI);
			this.rightArm.xRot = -1.45F - 0.25F * p;
			this.leftArm.xRot = -1.45F - 0.25F * p;
			this.rightForearm.xRot = -0.1F;
			this.leftForearm.xRot = -0.1F;
			this.torso.xRot = -0.12F * p;
		}

		// Shield ring flares out when shooting and drops/shudders when quenched
		if (entity.isQuenched()) {
			this.shieldRing.yRot = ageInTicks * 0.015F;
			this.shieldRing.y = 9.0F + Mth.sin(ageInTicks * 0.9F) * 0.4F;
			this.shieldRing.xRot = 0.14F;
		} else {
			float speed = state == CinderSentinelEntity.ANIM_SHOOT ? 0.18F : 0.08F;
			this.shieldRing.yRot = ageInTicks * speed;
			this.shieldRing.y = 4.5F + Mth.sin(ageInTicks * 0.11F) * 1.1F;
			this.shieldRing.xRot = 0.0F;
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
