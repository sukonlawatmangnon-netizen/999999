package com.greatone.mod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** เกราะของวีรบุรุษ - บัฟแบบเต็มชุดจัดการใน ModEvents */
public class HeroArmorItem extends ArmorItem {
    public HeroArmorItem(Type type, Properties props) {
        super(ModArmorMaterial.HERO, type, props);
    }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("เกราะของวีรบุรุษ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        tips.add(Component.literal("ใส่ครบชุด: ต้านทาน+พลังโจมตี+ความเร็ว+ฟื้นฟู+เลือดเพิ่ม+ไม่เจ็บตกสูง").withStyle(ChatFormatting.GRAY));
    }
}
