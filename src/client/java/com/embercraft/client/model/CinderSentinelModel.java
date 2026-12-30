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

public class CinderSentinelModel extends EntityModel<CinderSentinelEntity> {
	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart shieldRing;

	public CinderSentinelModel(ModelPart root) {
		this.root = root;
		this.head = root.getChild("head");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
		this.shieldRing = root.getChild("shield_ring");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition part = mesh.getRoot();

		part.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.2F)),
			PartPose.offset(0.0F, -2.0F, 0.0F));

		part.addOrReplaceChild("body", CubeListBuilder.create()
			.texOffs(0, 16).addBox(-5.0F, 0.0F, -3.5F, 10.0F, 13.0F, 7.0F),
			PartPose.offset(0.0F, -2.0F, 0.0F));

		part.addOrReplaceChild("right_arm", CubeListBuilder.create()
			.texOffs(34, 16).addBox(-3.5F, -1.0F, -2.5F, 4.0F, 13.0F, 5.0F),
			PartPose.offset(-5.5F, -1.0F, 0.0F));

		part.addOrReplaceChild("left_arm", CubeListBuilder.create()
			.texOffs(34, 16).mirror().addBox(-0.5F, -1.0F, -2.5F, 4.0F, 13.0F, 5.0F),
			PartPose.offset(5.5F, -1.0F, 0.0F));

		part.addOrReplaceChild("right_leg", CubeListBuilder.create()
			.texOffs(0, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 13.0F, 4.0F),
			PartPose.offset(-2.5F, 11.0F, 0.0F));

		part.addOrReplaceChild("left_leg", CubeListBuilder.create()
			.texOffs(0, 36).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 13.0F, 4.0F),
			PartPose.offset(2.5F, 11.0F, 0.0F));

		PartDefinition ring = part.addOrReplaceChild("shield_ring", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 0.0F));
		for (int i = 0; i < 4; i++) {
			float angle = i * (Mth.PI / 2.0F);
			float ox = Mth.cos(angle) * 10.5F;
			float oz = Mth.sin(angle) * 10.5F;
			ring.addOrReplaceChild("plate_" + i, CubeListBuilder.create()
				.texOffs(32, 0).addBox(-2.0F, -4.0F, -1.0F, 4.0F, 8.0F, 2.0F),
				PartPose.offsetAndRotation(ox, 0.0F, oz, 0.0F, -angle + Mth.PI / 2.0F, 0.0F));
		}

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(CinderSentinelEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
		this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

		this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 1.1F * limbSwingAmount;
		this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 1.1F * limbSwingAmount;
		this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.0F * limbSwingAmount;
		this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 1.0F * limbSwingAmount;

		// Orbiting molten shield ring slows/drops when quenched
		float speed = entity.isQuenched() ? 0.015F : 0.075F;
		this.shieldRing.yRot = ageInTicks * speed;
		this.shieldRing.y = (entity.isQuenched() ? 8.5F : 4.0F) + Mth.sin(ageInTicks * 0.1F) * 1.2F;
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
