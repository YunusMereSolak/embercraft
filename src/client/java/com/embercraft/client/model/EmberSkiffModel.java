package com.embercraft.client.model;

import com.embercraft.entity.EmberSkiffEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Bespoke animated 3D Ember Skiff model with obsidian hull, prow fin,
 * rowing oars, and optional chest.
 */
public class EmberSkiffModel extends HierarchicalModel<EmberSkiffEntity> {
	private final ModelPart root;
	private final ModelPart leftOar;
	private final ModelPart rightOar;
	private final ModelPart chest;

	public EmberSkiffModel(ModelPart root) {
		this.root = root;
		this.leftOar = root.getChild("left_oar");
		this.rightOar = root.getChild("right_oar");
		this.chest = root.getChild("chest");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		// Obsidian hull floor & raised sides
		root.addOrReplaceChild("bottom",
			CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, 0.0F, -14.0F, 18.0F, 3.0F, 28.0F),
			PartPose.offset(0.0F, 0.0F, 0.0F)
		);
		root.addOrReplaceChild("side_left",
			CubeListBuilder.create().texOffs(0, 30).addBox(-10.0F, -5.0F, -14.0F, 2.0F, 6.0F, 28.0F),
			PartPose.offset(0.0F, 0.0F, 0.0F)
		);
		root.addOrReplaceChild("side_right",
			CubeListBuilder.create().texOffs(0, 30).addBox(8.0F, -5.0F, -14.0F, 2.0F, 6.0F, 28.0F),
			PartPose.offset(0.0F, 0.0F, 0.0F)
		);
		root.addOrReplaceChild("prow",
			CubeListBuilder.create().texOffs(64, 0).addBox(-8.0F, -6.0F, -16.0F, 16.0F, 7.0F, 2.0F),
			PartPose.offset(0.0F, 0.0F, 0.0F)
		);
		root.addOrReplaceChild("stern",
			CubeListBuilder.create().texOffs(64, 12).addBox(-8.0F, -5.0F, 14.0F, 16.0F, 6.0F, 2.0F),
			PartPose.offset(0.0F, 0.0F, 0.0F)
		);
		root.addOrReplaceChild("left_oar",
			CubeListBuilder.create().texOffs(64, 44).addBox(-12.0F, -1.0F, -1.0F, 12.0F, 2.0F, 3.0F),
			PartPose.offset(-9.0F, -3.0F, 0.0F)
		);
		root.addOrReplaceChild("right_oar",
			CubeListBuilder.create().texOffs(64, 44).addBox(0.0F, -1.0F, -1.0F, 12.0F, 2.0F, 3.0F),
			PartPose.offset(9.0F, -3.0F, 0.0F)
		);
		root.addOrReplaceChild("chest",
			CubeListBuilder.create().texOffs(64, 24).addBox(-5.0F, -10.0F, 4.0F, 10.0F, 10.0F, 10.0F),
			PartPose.offset(0.0F, 0.0F, 0.0F)
		);

		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(EmberSkiffEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		this.chest.visible = entity.hasChest();
		float partial = ageInTicks - (float) entity.tickCount;
		float phase = Mth.lerp(Mth.clamp(partial, 0.0F, 1.0F), entity.prevPaddlePhase, entity.paddlePhase);
		this.leftOar.yRot = Mth.sin(phase) * 0.45F;
		this.leftOar.zRot = Mth.cos(phase) * 0.15F;
		this.rightOar.yRot = -Mth.sin(phase) * 0.45F;
		this.rightOar.zRot = -Mth.cos(phase) * 0.15F;
	}
}
