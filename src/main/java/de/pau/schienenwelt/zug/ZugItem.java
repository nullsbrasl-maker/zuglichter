package de.pau.schienenwelt.zug;

import java.util.List;

import de.pau.schienenwelt.Schienenwelt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Setzt einen ganzen Zug auf die angeklickte Schiene. Schleichen + Rechtsklick in die Luft: Wagenzahl. */
public class ZugItem extends Item {
    private final ZugTyp typ;

    public ZugItem(ZugTyp typ, Properties properties) {
        super(properties);
        this.typ = typ;
    }

    public ZugTyp typ() {
        return typ;
    }

    public static ItemStack stapel(ZugTyp typ, int wagen, int lack) {
        ItemStack stack = new ItemStack(Schienenwelt.ZUG_ITEMS.get(typ).get());
        CompoundTag tag = new CompoundTag();
        tag.putInt("Wagen", wagen);
        tag.putInt("Lack", lack);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private CompoundTag daten(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    public int wagen(ItemStack stack) {
        CompoundTag t = daten(stack);
        return typ.wagenBegrenzt(t.contains("Wagen") ? t.getInt("Wagen") : typ.standardWagen);
    }

    public int lack(ItemStack stack) {
        return daten(stack).getInt("Lack");
    }

    private void setze(ItemStack stack, int wagen, int lack) {
        CompoundTag t = daten(stack);
        t.putInt("Wagen", wagen);
        t.putInt("Lack", lack);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player spieler = ctx.getPlayer();
        if (Gleisweg.form(level, pos) == null) {
            if (spieler != null && spieler.isShiftKeyDown())
                return InteractionResult.PASS;
            if (!level.isClientSide && spieler != null)
                spieler.displayClientMessage(Component.translatable("schienenwelt.meldung.keine_schiene"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        Vec3 blick = spieler != null ? spieler.getLookAngle() : new Vec3(0, 0, 1);
        Gleisweg spitze = Gleisweg.ausBlick(level, pos, blick);
        ItemStack stack = ctx.getItemInHand();
        Zug zug = new Zug(Schienenwelt.ZUG.get(), level);
        if (spitze == null || !zug.einrichten(typ, wagen(stack), lack(stack), spitze)) {
            if (spieler != null)
                spieler.displayClientMessage(Component.translatable("schienenwelt.meldung.zu_kurz",
                    (int) Math.ceil(zug.gesamtlaenge())), true);
            return InteractionResult.FAIL;
        }
        level.addFreshEntity(zug);
        level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.4f, 1.4f);
        if (spieler != null) {
            spieler.displayClientMessage(Component.translatable("schienenwelt.meldung.gesetzt"), true);
            if (!spieler.isCreative())
                stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player spieler, InteractionHand hand) {
        ItemStack stack = spieler.getItemInHand(hand);
        if (!spieler.isShiftKeyDown())
            return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            if (typ.minWagen == typ.maxWagen) {
                int lack = (lack(stack) + 1) % typ.lacke.size();
                setze(stack, wagen(stack), lack);
                spieler.displayClientMessage(Component.translatable("schienenwelt.item.lack", typ.lack(lack).name()), true);
            } else {
                int n = typ.naechsteWagenzahl(wagen(stack));
                setze(stack, n, lack(stack));
                spieler.displayClientMessage(Component.translatable("schienenwelt.item.wagen", n), true);
            }
            level.playSound(null, spieler.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4f, 1.3f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> liste, TooltipFlag flag) {
        liste.add(Component.translatable("schienenwelt.item.info", wagen(stack), (int) typ.vmaxKmh)
            .withStyle(ChatFormatting.GRAY));
        liste.add(Component.translatable("schienenwelt.item.lack", typ.lack(lack(stack)).name())
            .withStyle(ChatFormatting.GRAY));
        liste.add(Component.translatable("schienenwelt.item.hilfe1").withStyle(ChatFormatting.DARK_AQUA));
        if (typ.minWagen != typ.maxWagen)
            liste.add(Component.translatable("schienenwelt.item.hilfe2").withStyle(ChatFormatting.DARK_AQUA));
        else
            liste.add(Component.translatable("schienenwelt.item.hilfe3").withStyle(ChatFormatting.DARK_AQUA));
    }
}
