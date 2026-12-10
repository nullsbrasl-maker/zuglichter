package de.pau.schienenwelt;

import de.pau.schienenwelt.strecke.HaltestelleBE;
import de.pau.schienenwelt.strecke.HaltestelleBlock;
import de.pau.schienenwelt.strecke.PrellbockBlock;
import de.pau.schienenwelt.strecke.SignalBE;
import de.pau.schienenwelt.strecke.SignalBlock;
import de.pau.schienenwelt.strecke.Streckenregister;
import de.pau.schienenwelt.strecke.TempoBE;
import de.pau.schienenwelt.strecke.TempoBlock;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugItem;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

@Mod(Schienenwelt.MODID)
public class Schienenwelt {
    public static final String MODID = "schienenwelt";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Zug>> ZUG = ENTITIES.register("zug",
        () -> EntityType.Builder.<Zug>of(Zug::new, MobCategory.MISC)
            .sized(1.0f, 1.0f).clientTrackingRange(16).updateInterval(2).fireImmune().build("zug"));

    public static final Map<ZugTyp, DeferredItem<ZugItem>> ZUG_ITEMS = new EnumMap<>(ZugTyp.class);

    static {
        for (ZugTyp typ : ZugTyp.values())
            ZUG_ITEMS.put(typ, ITEMS.register(typ.id, () -> new ZugItem(typ, new Item.Properties().stacksTo(1))));
    }

    private static BlockBehaviour.Properties metall() {
        return BlockBehaviour.Properties.of().strength(1.2f).sound(SoundType.METAL).noOcclusion();
    }

    public static final DeferredBlock<SignalBlock> SIGNAL = BLOCKS.register("signal",
        () -> new SignalBlock(metall().lightLevel(s -> 6)));
    public static final DeferredBlock<TempoBlock> TEMPOTAFEL = BLOCKS.register("tempotafel",
        () -> new TempoBlock(metall()));
    public static final DeferredBlock<HaltestelleBlock> BAHNHOFSSCHILD = BLOCKS.register("bahnhofsschild",
        () -> new HaltestelleBlock(metall().lightLevel(s -> 4)));
    public static final DeferredBlock<PrellbockBlock> PRELLBOCK = BLOCKS.register("prellbock",
        () -> new PrellbockBlock(BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.METAL).noOcclusion()));

    static {
        ITEMS.registerSimpleBlockItem(SIGNAL);
        ITEMS.registerSimpleBlockItem(TEMPOTAFEL);
        ITEMS.registerSimpleBlockItem(BAHNHOFSSCHILD);
        ITEMS.registerSimpleBlockItem(PRELLBOCK);
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SignalBE>> SIGNAL_BE =
        BLOCK_ENTITIES.register("signal", () -> BlockEntityType.Builder.of(SignalBE::new, SIGNAL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TempoBE>> TEMPO_BE =
        BLOCK_ENTITIES.register("tempotafel", () -> BlockEntityType.Builder.of(TempoBE::new, TEMPOTAFEL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HaltestelleBE>> HALT_BE =
        BLOCK_ENTITIES.register("bahnhofsschild",
            () -> BlockEntityType.Builder.of(HaltestelleBE::new, BAHNHOFSSCHILD.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("schienenwelt",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.schienenwelt"))
            .icon(() -> new ItemStack(ZUG_ITEMS.get(ZugTyp.ICE4).get()))
            .displayItems((parameter, ausgabe) -> {
                for (ZugTyp typ : ZugTyp.values())
                    ausgabe.accept(ZUG_ITEMS.get(typ).get());
                ausgabe.accept(SIGNAL.get());
                ausgabe.accept(TEMPOTAFEL.get());
                ausgabe.accept(BAHNHOFSSCHILD.get());
                ausgabe.accept(PRELLBOCK.get());
            })
            .build());

    public Schienenwelt(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        ENTITIES.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        Klaenge.SOUNDS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, Netz::registrieren);
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, e -> Streckenregister.leeren());
        Selbsttest.anmelden();
    }
}
