package de.pau.zuglichter;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Zuglichter.MODID)
public class Zuglichter {
    public static final String MODID = "zuglichter";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<LampenBlock> FRONTSCHEINWERFER =
        BLOCKS.register("frontscheinwerfer", () -> new LampenBlock(LampenArt.FRONT, lampe(LampenArt.FRONT)));
    public static final DeferredBlock<LampenBlock> SCHLUSSLICHT =
        BLOCKS.register("schlusslicht", () -> new LampenBlock(LampenArt.SCHLUSS, lampe(LampenArt.SCHLUSS)));
    public static final DeferredBlock<WechsellichtBlock> WECHSELLICHT =
        BLOCKS.register("wechsellicht", () -> new WechsellichtBlock(lampe(LampenArt.WECHSEL)));

    public static final DeferredBlock<LampenBlock> BLINKER =
        BLOCKS.register("blinker", () -> new LampenBlock(LampenArt.BLINKER, lampe(LampenArt.BLINKER)));
    public static final DeferredBlock<LampenBlock> BREMSLICHT =
        BLOCKS.register("bremslicht", () -> new LampenBlock(LampenArt.BREMS, lampe(LampenArt.BREMS)));

    public static final DeferredBlock<LampenBlock> INNENLICHT =
        BLOCKS.register("innenlicht", () -> new LampenBlock(LampenArt.INNEN, lampe(LampenArt.INNEN)));

    /** Unsichtbarer Hilfsblock, der die Umgebung vor einem Zug beleuchtet. */
    public static final DeferredBlock<LichtscheinBlock> LICHTSCHEIN =
        BLOCKS.register("lichtschein", () -> new LichtscheinBlock(BlockBehaviour.Properties.of()
            .replaceable().air().noCollission().noLootTable().noOcclusion()
            .pushReaction(PushReaction.DESTROY).lightLevel(s -> 14)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("zuglichter",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.zuglichter"))
            .icon(() -> new ItemStack(FRONTSCHEINWERFER.get()))
            .displayItems((parameter, ausgabe) -> {
                ausgabe.accept(FRONTSCHEINWERFER.get());
                ausgabe.accept(SCHLUSSLICHT.get());
                ausgabe.accept(WECHSELLICHT.get());
                ausgabe.accept(BLINKER.get());
                ausgabe.accept(BREMSLICHT.get());
                ausgabe.accept(INNENLICHT.get());
            })
            .build());

    static {
        ITEMS.registerSimpleBlockItem(FRONTSCHEINWERFER);
        ITEMS.registerSimpleBlockItem(SCHLUSSLICHT);
        ITEMS.registerSimpleBlockItem(WECHSELLICHT);
        ITEMS.registerSimpleBlockItem(BLINKER);
        ITEMS.registerSimpleBlockItem(BREMSLICHT);
        ITEMS.registerSimpleBlockItem(INNENLICHT);
    }

    private static BlockBehaviour.Properties lampe(LampenArt art) {
        return BlockBehaviour.Properties.of()
            .strength(0.8f)
            .sound(SoundType.METAL)
            .noOcclusion()
            .lightLevel(state -> art.helligkeit(state.getValue(LampenBlock.MODUS)));
    }

    public Zuglichter(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        ZugSounds.SOUNDS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, Pakete::registrieren);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> ZugLichtSteuerung.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, e -> ZugLichtSteuerung.beenden());
    }
}
