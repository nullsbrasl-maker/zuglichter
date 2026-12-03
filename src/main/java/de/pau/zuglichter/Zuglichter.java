package de.pau.zuglichter;

import de.pau.zuglichter.anzeige.AnkunftServer;
import de.pau.zuglichter.tuer.TuerArt;
import de.pau.zuglichter.tuer.TuerBlock;
import de.pau.zuglichter.tuer.ZugTueren;
import de.pau.zuglichter.anzeige.TafelBlock;
import de.pau.zuglichter.anzeige.TafelBlockEntity;
import de.pau.zuglichter.anzeige.AnzeigeBlock;
import de.pau.zuglichter.anzeige.AnzeigeBlockEntity;
import de.pau.zuglichter.anzeige.AnzeigeServer;
import de.pau.zuglichter.anzeige.ZugAnzeigen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredItem;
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

    public static final DeferredBlock<LampenBlock> ICE4_FRONT =
        BLOCKS.register("ice4_front", () -> new LampenBlock(LampenArt.FRONT, lampe(LampenArt.FRONT)));
    public static final DeferredBlock<LampenBlock> ICE4_SCHLUSS =
        BLOCKS.register("ice4_schluss", () -> new LampenBlock(LampenArt.SCHLUSS, lampe(LampenArt.SCHLUSS)));
    public static final DeferredBlock<WechsellichtBlock> ICE4_WECHSEL =
        BLOCKS.register("ice4_wechsel", () -> new WechsellichtBlock(lampe(LampenArt.WECHSEL)));
    public static final DeferredBlock<LampenBlock> BR146_FRONT =
        BLOCKS.register("br146_front", () -> new LampenBlock(LampenArt.FRONT, lampe(LampenArt.FRONT)));
    public static final DeferredBlock<LampenBlock> BR146_SCHLUSS =
        BLOCKS.register("br146_schluss", () -> new LampenBlock(LampenArt.SCHLUSS, lampe(LampenArt.SCHLUSS)));
    public static final DeferredBlock<WechsellichtBlock> BR146_WECHSEL =
        BLOCKS.register("br146_wechsel", () -> new WechsellichtBlock(lampe(LampenArt.WECHSEL)));
    public static final DeferredBlock<LampenBlock> ICE4_INNEN =
        BLOCKS.register("ice4_innen", () -> new LampenBlock(LampenArt.INNEN, lampe(LampenArt.INNEN)));
    public static final DeferredBlock<TuerBlock> ICE4_TUER =
        BLOCKS.register("ice4_tuer", () -> new TuerBlock(TuerArt.SCHIEBEN_EINSEITIG, BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<TuerBlock> TRAM_TUER =
        BLOCKS.register("tram_tuer", () -> new TuerBlock(TuerArt.SCHIEBEN_BEIDSEITIG, BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<TuerBlock> SBAHN_TUER =
        BLOCKS.register("sbahn_tuer", () -> new TuerBlock(TuerArt.SCHIEBEN_BEIDSEITIG, BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<TuerBlock> REGIO_TUER =
        BLOCKS.register("regio_tuer", () -> new TuerBlock(TuerArt.SCHIEBEN_EINSEITIG, BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<TuerBlock> DOSTO_TUER =
        BLOCKS.register("dosto_tuer", () -> new TuerBlock(TuerArt.SCHWENKEN, BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<TuerBlock> DUNKEL_TUER =
        BLOCKS.register("dunkel_tuer", () -> new TuerBlock(TuerArt.SCHIEBEN_EINSEITIG, BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<AnzeigeBlock> ZIELANZEIGE =
        BLOCKS.register("zielanzeige", () -> new AnzeigeBlock(BlockBehaviour.Properties.of()
            .strength(0.8f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<TafelBlock> ANKUNFTSTAFEL =
        BLOCKS.register("ankunftstafel", () -> new TafelBlock(BlockBehaviour.Properties.of()
            .strength(0.8f).sound(SoundType.METAL).noOcclusion(), false));
    public static final DeferredBlock<TafelBlock> ABFAHRTSTAFEL =
        BLOCKS.register("abfahrtstafel", () -> new TafelBlock(BlockBehaviour.Properties.of()
            .strength(0.8f).sound(SoundType.METAL).noOcclusion(), true));
    public static final DeferredItem<Item> WERKZEUG =
        ITEMS.register("anzeigen_werkzeug", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AnzeigeBlockEntity>> ANZEIGE_TYP =
        BLOCK_ENTITIES.register("zielanzeige", () -> BlockEntityType.Builder
            .of(AnzeigeBlockEntity::new, ZIELANZEIGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TafelBlockEntity>> TAFEL_TYP =
        BLOCK_ENTITIES.register("ankunftstafel", () -> BlockEntityType.Builder
            .of(TafelBlockEntity::new, ANKUNFTSTAFEL.get(), ABFAHRTSTAFEL.get()).build(null));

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
                ausgabe.accept(ICE4_FRONT.get());
                ausgabe.accept(ICE4_SCHLUSS.get());
                ausgabe.accept(ICE4_WECHSEL.get());
                ausgabe.accept(BR146_FRONT.get());
                ausgabe.accept(BR146_SCHLUSS.get());
                ausgabe.accept(BR146_WECHSEL.get());
                ausgabe.accept(ICE4_INNEN.get());
                ausgabe.accept(ICE4_TUER.get());
                ausgabe.accept(TRAM_TUER.get());
                ausgabe.accept(SBAHN_TUER.get());
                ausgabe.accept(REGIO_TUER.get());
                ausgabe.accept(DOSTO_TUER.get());
                ausgabe.accept(DUNKEL_TUER.get());
                ausgabe.accept(ZIELANZEIGE.get());
                ausgabe.accept(ANKUNFTSTAFEL.get());
                ausgabe.accept(ABFAHRTSTAFEL.get());
                ausgabe.accept(WERKZEUG.get());
            })
            .build());

    static {
        ITEMS.registerSimpleBlockItem(FRONTSCHEINWERFER);
        ITEMS.registerSimpleBlockItem(SCHLUSSLICHT);
        ITEMS.registerSimpleBlockItem(WECHSELLICHT);
        ITEMS.registerSimpleBlockItem(BLINKER);
        ITEMS.registerSimpleBlockItem(BREMSLICHT);
        ITEMS.registerSimpleBlockItem(INNENLICHT);
        ITEMS.registerSimpleBlockItem(ICE4_FRONT);
        ITEMS.registerSimpleBlockItem(ICE4_SCHLUSS);
        ITEMS.registerSimpleBlockItem(ICE4_WECHSEL);
        ITEMS.registerSimpleBlockItem(BR146_FRONT);
        ITEMS.registerSimpleBlockItem(BR146_SCHLUSS);
        ITEMS.registerSimpleBlockItem(BR146_WECHSEL);
        ITEMS.registerSimpleBlockItem(ICE4_INNEN);
        ITEMS.registerSimpleBlockItem(ICE4_TUER);
        ITEMS.registerSimpleBlockItem(TRAM_TUER);
        ITEMS.registerSimpleBlockItem(SBAHN_TUER);
        ITEMS.registerSimpleBlockItem(REGIO_TUER);
        ITEMS.registerSimpleBlockItem(DOSTO_TUER);
        ITEMS.registerSimpleBlockItem(DUNKEL_TUER);
        ITEMS.registerSimpleBlockItem(ZIELANZEIGE);
        ITEMS.registerSimpleBlockItem(ANKUNFTSTAFEL);
        ITEMS.registerSimpleBlockItem(ABFAHRTSTAFEL);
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
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(FMLCommonSetupEvent.class, e -> e.enqueueWork(ZugAnzeigen::anmelden));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer spieler)
                {
                AnzeigeServer.alleSenden(spieler);
                AnkunftServer.alleSenden(spieler);
            }
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, e -> {
            AnzeigeServer.vergessen();
            AnkunftServer.vergessen();
            ZugTueren.vergessen();
        });
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> ZugTueren.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> AnkunftServer.tick(e.getServer()));
        ZugSounds.SOUNDS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, Pakete::registrieren);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> ZugLichtSteuerung.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, e -> ZugLichtSteuerung.beenden());
    }
}
