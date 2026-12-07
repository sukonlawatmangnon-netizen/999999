package com.greatone.mod.client;

import com.greatone.mod.GreatOneMod;
import com.greatone.mod.entity.ForgottenGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class GuardianRenderer extends MobRenderer<ForgottenGuardianEntity, GuardianModel> {
    private static final ResourceLocation[] TEX = {
            new ResourceLocation(GreatOneMod.MODID, "textures/entity/guardian_p1.png"),
            new ResourceLocation(GreatOneMod.MODID, "textures/entity/guardian_p2.png"),
            new ResourceLocation(GreatOneMod.MODID, "textures/entity/guardian_p3.png")
    };

    public GuardianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GuardianModel(ctx.bakeLayer(GuardianModel.LAYER)), 2.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(ForgottenGuardianEntity e) {
        return TEX[Mth.clamp(e.getPhase(), 1, 3) - 1];
    }

    @Override
    protected void scale(ForgottenGuardianEntity e, PoseStack ps, float partial) {
        float s = switch (e.getPhase()) {
            case 1 -> 1.15F;   // ขนาดประมาณ Iron Golem
            case 2 -> 4.2F;    // ใหญ่กว่า Ender Dragon
            default -> 3.4F;   // ร่างแท้จริงสูงตระหง่าน
        };
        int tf = e.getTransform();
        if (tf > 0) {
            float t = tf + partial;
            s *= 1.0F + Mth.sin(t * 0.8F) * 0.03F + Math.min(t / 600F, 0.12F);
            ps.translate(Mth.sin(t * 2.1F) * 0.06F, 0, Mth.cos(t * 1.7F) * 0.06F);
        }
        ps.scale(s, s, s);
        this.shadowRadius = s * 0.9F;
    }

    @Override
    protected float getFlipDegrees(ForgottenGuardianEntity e) {
        return 0.0F; // ตอนตายไม่ล้มลงนอน แต่ลอยค้างแล้วสลายแบบอลังการ
    }

    @Override
    protected int getBlockLightLevel(ForgottenGuardianEntity e, BlockPos pos) {
        return e.getPhase() >= 2 ? 15 : super.getBlockLightLevel(e, pos);
    }

    @Override
    protected boolean shouldShowName(ForgottenGuardianEntity e) {
        return false; // ใช้บอสบาร์แทน
    }
}
