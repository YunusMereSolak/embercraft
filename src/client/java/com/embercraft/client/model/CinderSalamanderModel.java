package com.embercraft.client.model;

import com.embercraft.entity.CinderSalamanderEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Multi-joint 3D Cinder Salamander model with articulated legs, crested head,
 * 3-segment wagging tail, curled sit pose, and ore-sniffing bob animation.
 */
public class CinderSalamanderModel extends HierarchicalModel<CinderSalamanderEntity> {
	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart legFL;
	private final ModelPart legFR;
	private final ModelPart legBL;
	private final ModelPart legBR;
	private final ModelPart tail1;
	private final ModelPart tail2;
	private final ModelPart tailTip;

	public CinderSalamanderModel(ModelPart root) {
		this.root = root;
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.legFL = this.body.getChild("leg_fl");
		this.legFR = this.body.getChild("leg_fr");
		this.legBL = this.body.getChild("leg_bl");
		this.legBR = this.body.getChild("leg_br");
		this.tail1 = this.body.getChild("tail1");
		this.tail2 = this.tail1.getChild("tail2");
		this.tailTip = this.tail2.getChild("tail_tip");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild("body",
			CubeListBuilder.create().texOffs(0, 12).addBox(-3.0F, -2.5F, -5.0F, 6.0F, 4.0F, 10.0F, CubeDeformation.NONE),
			PartPose.offset(0.0F, 21.0F, 0.0F)
		);

		body.addOrReplaceChild("head",
			CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 3.0F, 5.0F)
				.texOffs(18, 0).addBox(-1.5F, -3.5F, -2.5F, 3.0F, 1.5F, 3.0F),
			PartPose.offset(0.0F, -0.2F, -5.0F)
		);

		CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 26).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
		body.addOrReplaceChild("leg_fl", leg, PartPose.offset(-3.0F, 0.0F, -3.0F));
		body.addOrReplaceChild("leg_fr", leg, PartPose.offset(3.0F, 0.0F, -3.0F));
		body.addOrReplaceChild("leg_bl", leg, PartPose.offset(-3.0F, 0.0F, 3.0F));
		body.addOrReplaceChild("leg_br", leg, PartPose.offset(3.0F, 0.0F, 3.0F));

		PartDefinition tail1 = body.addOrReplaceChild("tail1",
			CubeListBuilder.create().texOffs(32, 12).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 5.0F),
			PartPose.offset(0.0F, -0.2F, 5.0F)
		);
		PartDefinition tail2 = tail1.addOrReplaceChild("tail2",
			CubeListBuilder.create().texOffs(38, 20).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 4.0F),
			PartPose.offset(0.0F, 0.0F, 5.0F)
		);
		tail2.addOrReplaceChild("tail_tip",
			CubeListBuilder.create().texOffs(48, 16).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
			PartPose.offset(0.0F, 0.0F, 4.0F)
		);

		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(CinderSalamanderEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		boolean sitting = entity.isInSittingPose();
		int sniff = entity.getSniffTicks();

		this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.65F;
		this.head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F + (sniff > 0 ? Mth.sin(ageInTicks * 0.9F) * 0.22F : 0.0F);

		if (sitting) {
			this.body.y = 22.0F;
			this.legFL.xRot = -0.65F;
			this.legFR.xRot = -0.65F;
			this.legBL.xRot = -0.65F;
			this.legBR.xRot = -0.65F;
			this.tail1.yRot = 0.55F + Mth.sin(ageInTicks * 0.08F) * 0.08F;
			this.tail2.yRot = 0.65F;
			this.tailTip.yRot = 0.55F;
		} else {
			float walk = Mth.cos(limbSwing * 0.9F) * 0.75F * limbSwingAmount;
			this.legFL.xRot = walk;
			this.legBR.xRot = walk;
			this.legFR.xRot = -walk;
			this.legBL.xRot = -walk;
			float wag = Mth.sin(ageInTicks * 0.22F + limbSwing * 0.5F) * (0.18F + limbSwingAmount * 0.25F);
			this.tail1.yRot = wag;
			this.tail2.yRot = wag * 1.25F;
			this.tailTip.yRot = wag * 1.5F;
		}
	}

	public void setupShoulderPose(float ageInTicks) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		this.body.y = 22.0F;
		this.head.xRot = Mth.sin(ageInTicks * 0.1F) * 0.08F;
		this.legFL.xRot = -0.7F;
		this.legFR.xRot = -0.7F;
		this.legBL.xRot = -0.7F;
		this.legBR.xRot = -0.7F;
		this.tail1.yRot = 0.65F + Mth.sin(ageInTicks * 0.08F) * 0.06F;
		this.tail2.yRot = 0.72F;
		this.tailTip.yRot = 0.65F;
	}
}
