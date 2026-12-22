package de.draketsx.escalators;

import de.draketsx.escalators.content.EscalatorDriveBlock;
import de.draketsx.escalators.content.EscalatorDriveBlockEntity;
import de.draketsx.escalators.content.EscalatorSegmentBlock;
import de.draketsx.escalators.content.SegmentMaterial;
import de.draketsx.escalators.content.SegmentType;
import de.draketsx.escalators.content.EscalatorIndicatorBlock;
import de.draketsx.escalators.content.EscalatorPlannerItem;
import de.draketsx.escalators.content.HalfSlopeSegmentBlock;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    private static final String ID = CreateEscalators.MOD_ID;
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 6.0f)
                .sound(SoundType.NETHERITE_BLOCK).noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    public static final RegistryObject<EscalatorDriveBlock> ESCALATOR_DRIVE = BLOCKS.register("escalator_drive",
            () -> new EscalatorDriveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(1.5f, 6.0f)
                    .sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK)));
    public static final Map<SegmentMaterial, RegistryObject<EscalatorSegmentBlock>> WALKWAYS = new EnumMap<>(SegmentMaterial.class);
    public static final Map<SegmentMaterial, RegistryObject<EscalatorSegmentBlock>> ESCALATORS = new EnumMap<>(SegmentMaterial.class);
    public static final Map<SegmentMaterial, RegistryObject<Item>> SEGMENT_ITEMS = new LinkedHashMap<>();
    public static final List<RegistryObject<Item>> ALL_SEGMENT_ITEMS = new ArrayList<>();
    public static final List<RegistryObject<EscalatorSegmentBlock>> ALL_SEGMENT_BLOCKS = new ArrayList<>();

    private static RegistryObject<EscalatorSegmentBlock> segment(SegmentMaterial m, SegmentType type) {
        String id = m.prefix + type.id;
        RegistryObject<EscalatorSegmentBlock> block = BLOCKS.register(id, () -> type.half
                ? new HalfSlopeSegmentBlock(metal(), type, m)
                : new EscalatorSegmentBlock(metal(), type, m));
        ALL_SEGMENT_BLOCKS.add(block);
        ALL_SEGMENT_ITEMS.add(ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    static {
        for (SegmentMaterial m : SegmentMaterial.values()) {
            ESCALATORS.put(m, segment(m, SegmentType.ESCALATOR));
            WALKWAYS.put(m, segment(m, SegmentType.WALKWAY));
            segment(m, SegmentType.GENTLE_ESCALATOR);
            segment(m, SegmentType.RAMP);
            segment(m, SegmentType.LANDING);
        }
    }

    public static final RegistryObject<EscalatorSegmentBlock> WALKWAY = WALKWAYS.get(SegmentMaterial.STEEL);
    public static final RegistryObject<EscalatorSegmentBlock> ESCALATOR = ESCALATORS.get(SegmentMaterial.STEEL);

    public static final RegistryObject<Item> ESCALATOR_DRIVE_ITEM = ITEMS.register("escalator_drive",
            () -> new BlockItem(ESCALATOR_DRIVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ESCALATOR_ITEM = ALL_SEGMENT_ITEMS.get(0);
    public static final RegistryObject<Item> WALKWAY_ITEM = ALL_SEGMENT_ITEMS.get(1);

    public static final RegistryObject<EscalatorIndicatorBlock> INDICATOR = BLOCKS.register("escalator_indicator",
            () -> new EscalatorIndicatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f)
                    .sound(SoundType.LANTERN).noOcclusion()));
    public static final RegistryObject<Item> INDICATOR_ITEM = ITEMS.register("escalator_indicator",
            () -> new BlockItem(INDICATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> PLANNER = ITEMS.register("escalator_planner",
            () -> new EscalatorPlannerItem(new Item.Properties().stacksTo(1)));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<EscalatorDriveBlockEntity>> ESCALATOR_DRIVE_BE = BLOCK_ENTITIES.register("escalator_drive",
            () -> BlockEntityType.Builder.of((pos, state) -> new EscalatorDriveBlockEntity(ModRegistry.ESCALATOR_DRIVE_BE.get(), pos, state),
                    ESCALATOR_DRIVE.get()).build(null));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_escalators"))
            .icon(() -> new ItemStack(ESCALATOR_ITEM.get()))
            .displayItems((params, out) -> {
                out.accept(ESCALATOR_DRIVE_ITEM.get());
                out.accept(PLANNER.get());
                out.accept(INDICATOR_ITEM.get());
                for (RegistryObject<Item> item : ALL_SEGMENT_ITEMS)
                    out.accept(item.get());
            })
            .build());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        TABS.register(bus);
    }

    private ModRegistry() {}
}
