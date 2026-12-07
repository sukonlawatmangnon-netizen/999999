package com.greatone.mod.client;

import com.greatone.mod.GreatOneMod;
import com.greatone.mod.entity.GreatSheepEntity;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

/** แกะขนเทาขนฟู - ใช้โครง Quadruped (หัว/ตัว/ขา) พร้อมขนหนา */
public class GreatSheepModel extends QuadrupedModel<GreatSheepEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(GreatOneMod.MODID, "great_sheep"), "main");

    public GreatSheepModel(ModelPart root) {
        super(root, false, 8.0F, 4.0F, 2.0F, 2.0F, 24);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = QuadrupedModel.createBodyMesh(12, CubeDeformation.NONE);
        PartDefinition root = mesh.getRoot();
        // ขนหนาๆ บนตัว และขนรอบหัว
        root.getChild("body").addOrReplaceChild("wool",
                CubeListBuilder.create().texOffs(28, 8).addBox(-5, -10, -7, 10, 16, 8, new CubeDeformation(1.7F)), PartPose.ZERO);
        root.getChild("head").addOrReplaceChild("head_wool",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -9, -4, 8, 3, 8, new CubeDeformation(0.6F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
