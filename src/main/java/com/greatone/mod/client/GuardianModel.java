package com.greatone.mod.client;

import com.greatone.mod.GreatOneMod;
import com.greatone.mod.entity.ForgottenGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * โมเดลบอส 3 เฟสในคลาสเดียว
 *  - เฟส 1-2 : "sheep"  = โกเล็มแกะ (เฟส 2 มีหนามกลางหลัง และถูกขยายใหญ่ในเรนเดอร์เรอร์)
 *  - เฟส 3   : "truth"  = ร่างแท้จริง ผู้พิทักษ์ 12 มือ + วงแหวนพระจันทร์ + เมฆหมุน + ผ้าคาดพลิ้ว
 */
public class GuardianModel extends EntityModel<ForgottenGuardianEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(GreatOneMod.MODID, "guardian"), "main");

    private final ModelPart root, sheep, truth;
    private final ModelPart sBody, sHead, sArmL, sArmR, sLegL, sLegR, spikes;
    private final ModelPart halo, sashL, sashR;
    private final ModelPart[] hands = new ModelPart[12];
    private final ModelPart[] claws = new ModelPart[12];
    private final ModelPart[] clouds = new ModelPart[10];

    public GuardianModel(ModelPart root) {
        this.root = root;
        this.sheep = root.getChild("sheep");
        this.truth = root.getChild("truth");
        this.sBody = sheep.getChild("body");
        this.sHead = sheep.getChild("head");
        this.sArmL = sheep.getChild("arm_l");
        this.sArmR = sheep.getChild("arm_r");
        this.sLegL = sheep.getChild("leg_l");
        this.sLegR = sheep.getChild("leg_r");
        this.spikes = sheep.getChild("spikes");
        this.halo = truth.getChild("halo");
        this.sashL = truth.getChild("sash_l");
        this.sashR = truth.getChild("sash_r");
        for (int i = 0; i < 12; i++) {
            hands[i] = truth.getChild("hand" + i);
            claws[i] = hands[i].getChild("claw");
        }
        for (int i = 0; i < 10; i++) clouds[i] = truth.getChild("cloud" + i);
    }

    private static float cloudX(int i) { return Mth.cos(i * 0.628f) * 26f; }
    private static float cloudY(int i) { return Mth.sin(i * 0.628f) * 30f - 6f; }
    private static float cloudZ(int i) { return 8f + (i % 3) * 3f; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();

        // ===================== โกเล็มแกะ (เฟส 1-2) =====================
        PartDefinition sheep = r.addOrReplaceChild("sheep", CubeListBuilder.create(), PartPose.ZERO);
        sheep.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -10, -6, 16, 24, 12), PartPose.ZERO);
        sheep.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(0, 70).addBox(4, -7, -2, 4, 4, 4).addBox(7, -4, -2, 3, 6, 4)
                .addBox(-8, -7, -2, 4, 4, 4).addBox(-10, -4, -2, 3, 6, 4)
                .texOffs(32, 70).addBox(-2, -3, -6, 4, 3, 2)
                .texOffs(100, 100).addBox(-3.5F, -5, -4.2F, 2, 1, 1).addBox(1.5F, -5, -4.2F, 2, 1, 1),
                PartPose.offset(0, -10, -1));
        sheep.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(0, 50).addBox(-3, -2, -3, 6, 24, 6), PartPose.offset(-11, -8, 0));
        sheep.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(0, 50).addBox(-3, -2, -3, 6, 24, 6), PartPose.offset(11, -8, 0));
        sheep.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(40, 40).addBox(-3, 0, -3, 6, 10, 6), PartPose.offset(-4.5F, 14, 0));
        sheep.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(40, 40).addBox(-3, 0, -3, 6, 10, 6), PartPose.offset(4.5F, 14, 0));
        CubeListBuilder sp = CubeListBuilder.create().texOffs(100, 100);
        for (int j = 0; j < 5; j++) sp.addBox(-1, -18, -5 + j * 2.5F, 2, 8, 2);
        sheep.addOrReplaceChild("spikes", sp, PartPose.ZERO);

        // ===================== ร่างแท้จริง (เฟส 3) =====================
        PartDefinition t = r.addOrReplaceChild("truth", CubeListBuilder.create(), PartPose.ZERO);
        t.addOrReplaceChild("legs", CubeListBuilder.create().texOffs(0, 0).addBox(-3, 2, -2, 6, 22, 4), PartPose.ZERO);
        t.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(30, 0).addBox(-7, 0, -4, 14, 20, 8), PartPose.offset(0, 2, 0));
        t.addOrReplaceChild("sash_l", CubeListBuilder.create().texOffs(60, 0).addBox(-1, 0, -0.5F, 2, 24, 1), PartPose.offset(5, 4, -4));
        t.addOrReplaceChild("sash_r", CubeListBuilder.create().texOffs(60, 0).addBox(-1, 0, -0.5F, 2, 24, 1), PartPose.offset(-5, 4, -4));
        t.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 30).addBox(-6, -8, -3, 12, 14, 6), PartPose.offset(0, -4, 0));
        t.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 60).addBox(-2.5F, -11, -2.5F, 5, 11, 5), PartPose.offset(0, -12, 0));
        t.addOrReplaceChild("halo", CubeListBuilder.create().texOffs(0, 80).addBox(-9, -9, 0, 18, 18, 1), PartPose.offset(0, -18, 4));
        for (int i = 0; i < 12; i++) {
            PartDefinition hand = t.addOrReplaceChild("hand" + i, CubeListBuilder.create()
                    .texOffs(0, 100).addBox(-2, -16, -2, 4, 16, 4)
                    .texOffs(100, 100).addBox(-2.5F, -9, -2.5F, 5, 2, 5),
                    PartPose.offset(0, -6, 3));
            hand.addOrReplaceChild("claw", CubeListBuilder.create()
                    .texOffs(20, 100).addBox(-3, -6, -2, 6, 6, 4)
                    .texOffs(50, 100).addBox(-3, -12, -1, 1, 6, 1).addBox(-0.5F, -13, -1, 1, 7, 1).addBox(2, -12, -1, 1, 6, 1)
                    .addBox(3, -4, -1, 3, 1, 1),
                    PartPose.offset(0, -16, 0));
        }
        for (int i = 0; i < 10; i++) {
            t.addOrReplaceChild("cloud" + i, CubeListBuilder.create().texOffs(64, 112).addBox(-6, -4, -2, 12, 8, 4),
                    PartPose.offset(cloudX(i), cloudY(i), cloudZ(i)));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ForgottenGuardianEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        int ph = e.getPhase();
        sheep.visible = ph < 3;
        truth.visible = ph == 3;

        if (ph < 3) {
            spikes.visible = ph == 2;
            sHead.yRot = netHeadYaw * Mth.DEG_TO_RAD;
            sHead.xRot = headPitch * Mth.DEG_TO_RAD;
            float s = Mth.clamp(limbSwingAmount, 0f, 1f);
            sLegR.xRot = Mth.cos(limbSwing * 0.6662F) * 1.2F * s;
            sLegL.xRot = -sLegR.xRot;
            if (e.isCharging()) {
                sArmR.xRot = -2.3F + Mth.sin(age * 0.9F) * 0.15F;
                sArmL.xRot = -2.3F + Mth.cos(age * 0.9F) * 0.15F;
                sBody.xRot = 0.25F;
            } else {
                sArmR.xRot = -sLegR.xRot * 0.8F + Mth.sin(age * 0.07F) * 0.05F;
                sArmL.xRot = -sLegL.xRot * 0.8F - Mth.sin(age * 0.07F) * 0.05F;
                sBody.xRot = 0F;
            }
            sheep.y = ph == 2 ? Mth.sin(age * 0.05F) * 0.8F : 0F;
            return;
        }

        // ---------- เฟส 3 ----------
        truth.y = Mth.sin(age * 0.05F) * 1.6F;   // ลอยเอื่อยๆ
        halo.zRot = age * 0.02F;
        float spread = e.isCharging() ? 0.25F : 1.0F;       // รวบมือเข้าหาตัวตอนชาร์จท่าไม้ตาย
        int cast = e.getCastHand();
        for (int i = 0; i < 12; i++) {
            float base = i * (Mth.TWO_PI / 12F) * spread;
            float sway = Mth.sin(age * 0.06F + i * 1.3F) * 0.12F;
            boolean casting = cast == i;
            hands[i].zRot = base + sway + (casting ? Mth.sin(age * 1.8F) * 0.25F : 0F);
            hands[i].xRot = casting ? -0.7F : Mth.sin(age * 0.04F + i) * 0.08F;
            hands[i].yRot = Mth.cos(age * 0.05F + i) * 0.08F;
            claws[i].xRot = Mth.sin(age * 0.1F + i) * 0.25F - (casting ? 0.6F : 0F);
        }
        for (int i = 0; i < 10; i++) {
            ModelPart c = clouds[i];
            c.x = cloudX(i) + Mth.cos(age * 0.02F + i) * 3F;
            c.y = cloudY(i) + Mth.sin(age * 0.035F + i * 0.7F) * 3F;
            c.z = cloudZ(i);
            c.yRot = Mth.sin(age * 0.02F + i) * 0.35F;
            c.zRot = Mth.sin(age * 0.015F + i * 2F) * 0.2F;
        }
        sashL.xRot = 0.15F + Mth.sin(age * 0.08F) * 0.18F;
        sashR.xRot = 0.15F + Mth.sin(age * 0.08F + 1.5F) * 0.18F;
        sashL.zRot = Mth.sin(age * 0.06F) * 0.1F;
        sashR.zRot = -Mth.sin(age * 0.06F) * 0.1F;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer buf, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, buf, light, overlay, r, g, b, a);
    }
}
