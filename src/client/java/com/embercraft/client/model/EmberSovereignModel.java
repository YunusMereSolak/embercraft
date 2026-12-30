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

public class EmberSovereignModel extends EntityModel<EmberSovereignEntity> {
	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart crown;

	public EmberSovereignModel(ModelPart root) {
		this.root = root;
		this.head = root.getChild("head");
		this.crown = this.head.getChild("crown");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition part = mesh.getRoot();

		PartDefinition head = part.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F),
			PartPose.offset(0.0F, -12.0F, 0.0F));

		head.addOrReplaceChild("crown", CubeListBuilder.create()
			.texOffs(40, 0).addBox(-6.0F, -15.0F, -1.5F, 3.0F, 6.0F, 3.0F)
			.texOffs(40, 0).addBox(3.0F, -15.0F, -1.5F, 3.0F, 6.0F, 3.0F)
			.texOffs(52, 0).addBox(-2.0F, -16.5F, -2.0F, 4.0F, 7.0F, 4.0F),
			PartPose.ZERO);

		part.addOrReplaceChild("body", CubeListBuilder.create()
			.texOffs(0, 20).addBox(-7.5F, 0.0F, -5.0F, 15.0F, 18.0F, 10.0F, new CubeDeformation(0.3F)),
			PartPose.offset(0.0F, -12.0F, 0.0F));

		part.addOrReplaceChild("right_arm", CubeListBuilder.create()
			.texOffs(50, 20).addBox(-6.0F, -2.0F, -3.5F, 6.0F, 19.0F, 7.0F),
			PartPose.offset(-7.8F, -10.0F, 0.0F));

		part.addOrReplaceChild("left_arm", CubeListBuilder.create()
			.texOffs(50, 20).mirror().addBox(0.0F, -2.0F, -3.5F, 6.0F, 19.0F, 7.0F),
			PartPose.offset(7.8F, -10.0F, 0.0F));

		part.addOrReplaceChild("right_leg", CubeListBuilder.create()
			.texOffs(0, 48).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 18.0F, 6.0F),
			PartPose.offset(-4.0F, 6.0F, 0.0F));

		part.addOrReplaceChild("left_leg", CubeListBuilder.create()
			.texOffs(0, 48).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 18.0F, 6.0F),
			PartPose.offset(4.0F, 6.0F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(EmberSovereignEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
		this.head.xRot = headPitch * ((float) Math.PI / 180.0F);
		this.crown.y = entity.isEnraged() ? Mth.sin(ageInTicks * 0.25F) * 0.8F - 1.0F : 0.0F;

		int anim = entity.getAttackAnimTicks();
		if (anim > 0) {
			float slam = Mth.sin((anim / 20.0F) * Mth.PI);
			this.rightArm.xRot = -2.2F * slam;
			this.leftArm.xRot = -2.2F * slam;
		} else {
			this.rightArm.xRot = Mth.cos(limbSwing * 0.55F + Mth.PI) * 0.9F * limbSwingAmount;
			this.leftArm.xRot = Mth.cos(limbSwing * 0.55F) * 0.9F * limbSwingAmount;
		}

		this.rightLeg.xRot = Mth.cos(limbSwing * 0.55F) * 0.85F * limbSwingAmount;
		this.leftLeg.xRot = Mth.cos(limbSwing * 0.55F + Mth.PI) * 0.85F * limbSwingAmount;
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
		this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
