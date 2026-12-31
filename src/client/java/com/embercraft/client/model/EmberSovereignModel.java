package com.embercraft.client.model;

import com.embercraft.entity.EmberSovereignEntity;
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
 * Towering Ember Sovereign model with floating crown/horns, breathing furnace chest,
 * 2-joint articulated arms, and distinct Flame Wave / Ring Slam / Summon / Melee animations.
 */
public class EmberSovereignModel extends EntityModel<EmberSovereignEntity> {
	private final ModelPart root;
	private final ModelPart torso;
	private final ModelPart head;
	private final ModelPart crown;
	private final ModelPart rightArm;
	private final ModelPart rightForearm;
	private final ModelPart leftArm;
	private final ModelPart leftForearm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public EmberSovereignModel(ModelPart root) {
		this.root = root;
		this.torso = root.getChild("torso");
		this.head = this.torso.getChild("head");
		this.crown = this.head.getChild("crown");
		this.rightArm = this.torso.getChild("right_arm");
		this.rightForearm = this.rightArm.getChild("right_forearm");
		this.leftArm = this.torso.getChild("left_arm");
		this.leftForearm = this.leftArm.getChild("left_forearm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
			.texOffs(0, 20).addBox(-7.5F, -18.0F, -5.0F, 15.0F, 18.0F, 10.0F, new CubeDeformation(0.3F)),
			PartPose.offset(0.0F, 6.0F, 0.0F));

		PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F),
			PartPose.offset(0.0F, -18.0F, 0.0F));

		head.addOrReplaceChild("crown", CubeListBuilder.create()
			.texOffs(40, 0).addBox(-7.0F, -15.5F, -1.5F, 3.0F, 7.0F, 3.0F)
			.texOffs(40, 0).addBox(4.0F, -15.5F, -1.5F, 3.0F, 7.0F, 3.0F)
			.texOffs(52, 0).addBox(-2.0F, -17.5F, -2.0F, 4.0F, 8.0F, 4.0F),
			PartPose.ZERO);

		PartDefinition rArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
			.texOffs(50, 20).addBox(-6.5F, -2.0F, -3.5F, 6.5F, 9.5F, 7.0F)
			.texOffs(76, 20).addBox(-7.5F, -4.0F, -4.5F, 8.0F, 4.5F, 9.0F),
			PartPose.offset(-7.8F, -16.0F, 0.0F));
		rArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
			.texOffs(50, 38).addBox(-3.0F, 0.0F, -3.2F, 6.0F, 10.5F, 6.4F),
			PartPose.offset(-3.2F, 7.5F, 0.0F));

		PartDefinition lArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
			.texOffs(50, 20).mirror().addBox(0.0F, -2.0F, -3.5F, 6.5F, 9.5F, 7.0F)
			.texOffs(76, 20).mirror().addBox(-0.5F, -4.0F, -4.5F, 8.0F, 4.5F, 9.0F),
			PartPose.offset(7.8F, -16.0F, 0.0F));
		lArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
			.texOffs(50, 38).mirror().addBox(-3.0F, 0.0F, -3.2F, 6.0F, 10.5F, 6.4F),
			PartPose.offset(3.2F, 7.5F, 0.0F));

		root.addOrReplaceChild("right_leg", CubeListBuilder.create()
			.texOffs(0, 48).addBox(-3.2F, 0.0F, -3.2F, 6.4F, 18.0F, 6.4F),
			PartPose.offset(-4.0F, 6.0F, 0.0F));

		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
			.texOffs(0, 48).mirror().addBox(-3.2F, 0.0F, -3.2F, 6.4F, 18.0F, 6.4F),
			PartPose.offset(4.0F, 6.0F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	public ModelPart root() {
		return this.root;
	}

	private void resetPose() {
		this.torso.y = 6.0F;
		this.torso.xRot = 0.0F;
		this.torso.yRot = 0.0F;
		this.head.xRot = 0.0F;
		this.head.yRot = 0.0F;
		this.crown.y = 0.0F;
		this.crown.yRot = 0.0F;
		this.rightArm.xRot = 0.0F;
		this.rightArm.yRot = 0.0F;
		this.rightArm.zRot = 0.12F;
		this.leftArm.xRot = 0.0F;
		this.leftArm.yRot = 0.0F;
		this.leftArm.zRot = -0.12F;
		this.rightForearm.xRot = -0.35F;
		this.leftForearm.xRot = -0.35F;
		this.rightLeg.xRot = 0.0F;
		this.leftLeg.xRot = 0.0F;
	}

	@Override
	public void setupAnim(EmberSovereignEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		resetPose();
		this.head.yRot = Mth.clamp(netHeadYaw, -70.0F, 70.0F) * ((float) Math.PI / 180.0F);
		this.head.xRot = Mth.clamp(headPitch, -55.0F, 55.0F) * ((float) Math.PI / 180.0F);

		boolean enraged = entity.isEnraged();
		this.crown.y = enraged ? -1.4F + Mth.sin(ageInTicks * 0.25F) * 0.85F : Mth.sin(ageInTicks * 0.08F) * 0.25F;
		this.crown.yRot = enraged ? ageInTicks * 0.08F : 0.0F;

		this.torso.y = 6.0F + Mth.sin(ageInTicks * 0.09F) * 0.5F;
		this.torso.yRot = Mth.sin(limbSwing * 0.55F) * 0.14F * limbSwingAmount;
		this.torso.xRot = enraged ? 0.09F : 0.03F;

		this.rightLeg.xRot = Mth.cos(limbSwing * 0.55F) * 0.85F * limbSwingAmount;
		this.leftLeg.xRot = Mth.cos(limbSwing * 0.55F + Mth.PI) * 0.85F * limbSwingAmount;
		this.rightArm.xRot = Mth.cos(limbSwing * 0.55F + Mth.PI) * 0.8F * limbSwingAmount;
		this.leftArm.xRot = Mth.cos(limbSwing * 0.55F) * 0.8F * limbSwingAmount;
		this.rightArm.zRot = 0.12F;
		this.leftArm.zRot = -0.12F;
		this.rightForearm.xRot = -0.35F;
		this.leftForearm.xRot = -0.35F;

		int state = entity.getAnimState();
		int anim = entity.getAttackAnimTicks();
		if (anim <= 0) {
			return;
		}
		switch (state) {
			case EmberSovereignEntity.ANIM_RING_SLAM -> {
				// Smooth wind-up (0..0.35) -> heavy slam down (0.35..0.60) -> smooth recovery (0.60..1.0)
				float t = Mth.clamp(1.0F - (anim / 24.0F), 0.0F, 1.0F);
				if (t < 0.35F) {
					float raise = t / 0.35F;
					this.rightArm.xRot = -2.65F * raise;
					this.leftArm.xRot = -2.65F * raise;
					this.torso.xRot = -0.25F * raise;
				} else if (t < 0.60F) {
					float slam = (t - 0.35F) / 0.25F;
					this.rightArm.xRot = Mth.lerp(slam, -2.65F, 0.35F);
					this.leftArm.xRot = Mth.lerp(slam, -2.65F, 0.35F);
					this.torso.xRot = Mth.lerp(slam, -0.25F, 0.42F);
					this.torso.y = 6.0F + 2.5F * slam;
				} else {
					float recover = (t - 0.60F) / 0.40F;
					float restTorsoX = enraged ? 0.09F : 0.03F;
					this.rightArm.xRot = Mth.lerp(recover, 0.35F, 0.0F);
					this.leftArm.xRot = Mth.lerp(recover, 0.35F, 0.0F);
					this.torso.xRot = Mth.lerp(recover, 0.42F, restTorsoX);
					this.torso.y = Mth.lerp(recover, 8.5F, 6.0F);
				}
			}
			case EmberSovereignEntity.ANIM_FLAME_WAVE -> {
				float p = Mth.sin((anim / 18.0F) * Mth.PI);
				this.rightArm.xRot = -1.55F * p;
				this.leftArm.xRot = -1.55F * p;
				this.rightArm.zRot = -0.35F * p;
				this.leftArm.zRot = 0.35F * p;
				this.torso.xRot = 0.18F * p;
			}
			case EmberSovereignEntity.ANIM_SUMMON -> {
				float p = Mth.sin((anim / 22.0F) * Mth.PI);
				this.rightArm.zRot = 1.25F * p;
				this.leftArm.zRot = -1.25F * p;
				this.head.xRot = -0.35F * p;
			}
			case EmberSovereignEntity.ANIM_MELEE -> {
				float p = Mth.sin((anim / 16.0F) * Mth.PI);
				this.torso.yRot = -0.45F * p;
				this.rightArm.xRot = -2.1F * p;
				this.rightForearm.xRot = -0.6F * p;
			}
			default -> {
			}
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
