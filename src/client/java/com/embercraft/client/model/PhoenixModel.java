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
 * Articulated 3D Phoenix model with 2-joint wings, regal crest, 3 flowing tail plumes,
 * soaring flap, dive-bomb sweep, cyclone spin, and full 80-tick Rebirth from the Ashes animation.
 */
public class PhoenixModel extends EntityModel<PhoenixEntity> {
	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftWingInner;
	private final ModelPart leftWingTip;
	private final ModelPart rightWingInner;
	private final ModelPart rightWingTip;
	private final ModelPart tailCenter;
	private final ModelPart tailLeft;
	private final ModelPart tailRight;

	public PhoenixModel(ModelPart root) {
		this.root = root;
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.leftWingInner = this.body.getChild("left_wing_inner");
		this.leftWingTip = this.leftWingInner.getChild("left_wing_tip");
		this.rightWingInner = this.body.getChild("right_wing_inner");
		this.rightWingTip = this.rightWingInner.getChild("right_wing_tip");
		this.tailCenter = this.body.getChild("tail_center");
		this.tailLeft = this.body.getChild("tail_left");
		this.tailRight = this.body.getChild("tail_right");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-6.0F, -5.0F, -10.0F, 12.0F, 10.0F, 20.0F),
			PartPose.offset(0.0F, 6.0F, 0.0F));

		// Head, crest & beak
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(0, 30).addBox(-4.0F, -6.0F, -8.0F, 8.0F, 8.0F, 9.0F)
			.texOffs(34, 30).addBox(-1.5F, -2.5F, -12.5F, 3.0F, 3.5F, 5.0F)
			.texOffs(50, 30).addBox(-2.0F, -12.0F, -4.0F, 4.0F, 7.0F, 2.0F)
			.texOffs(62, 30).addBox(-1.0F, -14.0F, 0.0F, 2.0F, 8.0F, 2.0F),
			PartPose.offset(0.0F, -2.0F, -10.0F));

		// Talons
		body.addOrReplaceChild("talons", CubeListBuilder.create()
			.texOffs(44, 0).addBox(-4.5F, 5.0F, 0.0F, 2.0F, 6.0F, 2.0F)
			.texOffs(44, 0).addBox(2.5F, 5.0F, 0.0F, 2.0F, 6.0F, 2.0F),
			PartPose.ZERO);

		// Left articulated 2-joint wing
		PartDefinition leftInner = body.addOrReplaceChild("left_wing_inner", CubeListBuilder.create()
			.texOffs(0, 48).addBox(0.0F, -1.5F, -6.0F, 18.0F, 2.5F, 14.0F),
			PartPose.offset(6.0F, -2.0F, -2.0F));
		leftInner.addOrReplaceChild("left_wing_tip", CubeListBuilder.create()
			.texOffs(0, 66).addBox(0.0F, -1.0F, -5.0F, 18.0F, 1.5F, 11.0F),
			PartPose.offset(18.0F, 0.0F, 0.5F));

		// Right articulated 2-joint wing
		PartDefinition rightInner = body.addOrReplaceChild("right_wing_inner", CubeListBuilder.create()
			.texOffs(0, 48).mirror().addBox(-18.0F, -1.5F, -6.0F, 18.0F, 2.5F, 14.0F),
			PartPose.offset(-6.0F, -2.0F, -2.0F));
		rightInner.addOrReplaceChild("right_wing_tip", CubeListBuilder.create()
			.texOffs(0, 66).mirror().addBox(-18.0F, -1.0F, -5.0F, 18.0F, 1.5F, 11.0F),
			PartPose.offset(-18.0F, 0.0F, 0.5F));

		// 3 flowing tail plumes
		body.addOrReplaceChild("tail_center", CubeListBuilder.create()
			.texOffs(64, 0).addBox(-2.5F, -1.0F, 0.0F, 5.0F, 1.5F, 24.0F),
			PartPose.offset(0.0F, -1.0F, 10.0F));
		body.addOrReplaceChild("tail_left", CubeListBuilder.create()
			.texOffs(64, 28).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 1.5F, 20.0F),
			PartPose.offsetAndRotation(3.5F, -0.5F, 10.0F, 0.0F, 0.28F, 0.0F));
		body.addOrReplaceChild("tail_right", CubeListBuilder.create()
			.texOffs(64, 28).mirror().addBox(-2.0F, -1.0F, 0.0F, 4.0F, 1.5F, 20.0F),
			PartPose.offsetAndRotation(-3.5F, -0.5F, 10.0F, 0.0F, -0.28F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(PhoenixEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.5F;
		this.head.xRot = headPitch * ((float) Math.PI / 180.0F) * 0.5F;

		// Full Rebirth from the Ashes animation (0..80 ticks)
		if (entity.isRebirthing()) {
			int t = entity.getRebirthTicks();
			if (t < 35) {
				// Cocoon fold-in
				float fold = Math.min(1.0F, t / 20.0F);
				this.body.xRot = 0.45F * fold;
				this.body.y = 6.0F + 5.0F * fold;
				this.leftWingInner.zRot = 1.25F * fold;
				this.rightWingInner.zRot = -1.25F * fold;
				this.leftWingTip.zRot = 0.85F * fold;
				this.rightWingTip.zRot = -0.85F * fold;
				this.body.yRot = t * 0.05F;
				this.tailCenter.xRot = -0.55F * fold;
				this.tailLeft.xRot = -0.45F * fold;
				this.tailRight.xRot = -0.45F * fold;
			} else if (t < 60) {
				// Charging tremor
				float shake = Mth.sin(t * 2.2F) * 0.08F;
				float spread = 1.0F - ((t - 35.0F) / 25.0F) * 0.7F;
				this.body.xRot = 0.25F * spread;
				this.body.y = 8.0F - (t - 35.0F) * 0.1F;
				this.leftWingInner.zRot = 1.25F * spread + shake;
				this.rightWingInner.zRot = -1.25F * spread - shake;
				this.leftWingTip.zRot = 0.7F * spread;
				this.rightWingTip.zRot = -0.7F * spread;
				this.body.yRot = t * 0.18F;
				this.tailCenter.xRot = -0.45F * spread + shake;
				this.tailLeft.xRot = -0.35F * spread - shake;
				this.tailRight.xRot = -0.35F * spread - shake;
			} else {
				// Glorious rebirth spread ascent
				float open = Math.min(1.0F, (t - 60.0F) / 10.0F);
				this.body.xRot = -0.35F * open;
				this.body.y = 5.0F - open * 2.5F;
				this.body.yRot = 0.0F;
				this.leftWingInner.zRot = -0.35F * open + Mth.sin(t * 0.6F) * 0.18F;
				this.rightWingInner.zRot = 0.35F * open - Mth.sin(t * 0.6F) * 0.18F;
				this.leftWingTip.zRot = -0.2F * open;
				this.rightWingTip.zRot = 0.2F * open;
				this.tailCenter.xRot = 0.35F * open + Mth.sin(t * 0.5F) * 0.12F;
				this.tailLeft.xRot = 0.25F * open;
				this.tailRight.xRot = 0.25F * open;
			}
			return;
		}

		// Normal soaring / combat animations
		this.body.yRot = 0.0F;
		float bob = Mth.sin(ageInTicks * 0.14F) * 1.4F;
		this.body.y = 6.0F + bob;

		int attackState = entity.getAttackState();
		if (attackState == PhoenixEntity.ATTACK_DIVE_BOMB) {
			this.body.xRot = 0.65F;
			this.leftWingInner.zRot = 0.25F;
			this.rightWingInner.zRot = -0.25F;
			this.leftWingTip.zRot = 0.35F;
			this.rightWingTip.zRot = -0.35F;
		} else if (attackState == PhoenixEntity.ATTACK_CYCLONE) {
			this.body.yRot = ageInTicks * 0.75F;
			this.body.xRot = -0.2F;
			this.leftWingInner.zRot = -0.45F + Mth.sin(ageInTicks * 0.6F) * 0.25F;
			this.rightWingInner.zRot = 0.45F - Mth.sin(ageInTicks * 0.6F) * 0.25F;
			this.leftWingTip.zRot = -0.25F;
			this.rightWingTip.zRot = 0.25F;
		} else if (attackState == PhoenixEntity.ATTACK_FEATHER_BARRAGE) {
			float fastFlap = Mth.sin(ageInTicks * 0.65F);
			this.head.xRot -= 0.2F;
			this.body.xRot = -0.15F;
			this.leftWingInner.zRot = fastFlap * 0.75F;
			this.rightWingInner.zRot = -fastFlap * 0.75F;
			this.leftWingTip.zRot = fastFlap * 0.5F;
			this.rightWingTip.zRot = -fastFlap * 0.5F;
		} else {
			float flapSpeed = entity.isReborn() ? 0.32F : 0.24F;
			float flap = Mth.sin(ageInTicks * flapSpeed);
			this.body.xRot = Mth.sin(ageInTicks * 0.09F) * 0.08F;
			this.leftWingInner.zRot = flap * 0.55F;
			this.rightWingInner.zRot = -flap * 0.55F;
			this.leftWingTip.zRot = Mth.sin(ageInTicks * flapSpeed - 0.7F) * 0.45F;
			this.rightWingTip.zRot = -Mth.sin(ageInTicks * flapSpeed - 0.7F) * 0.45F;
		}

		// Graceful flowing tail wave
		this.tailCenter.xRot = Mth.sin(ageInTicks * 0.18F) * 0.16F - 0.08F;
		this.tailLeft.xRot = Mth.sin(ageInTicks * 0.18F - 0.5F) * 0.14F - 0.05F;
		this.tailRight.xRot = Mth.sin(ageInTicks * 0.18F - 0.5F) * 0.14F - 0.05F;
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
