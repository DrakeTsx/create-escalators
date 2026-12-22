package de.draketsx.escalators.client;

import de.draketsx.escalators.CreateEscalators;
import de.draketsx.escalators.ModRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import de.draketsx.escalators.content.EscalatorSegmentBlock;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.createmod.ponder.foundation.PonderIndex;
import de.draketsx.escalators.client.ponder.EscalatorPonderPlugin;

@Mod.EventBusSubscriber(modid = CreateEscalators.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.ESCALATOR_DRIVE_BE.get(), EscalatorDriveRenderer::new);
    }

    /** Farbe des Handlaufs: tintindex 0 im Modell. */
    public static int handrailColor(DyeColor color) {
        float[] c = color.getTextureDiffuseColors();
        return ((int) (c[0] * 255) << 16) | ((int) (c[1] * 255) << 8) | (int) (c[2] * 255);
    }

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        Block[] blocks = ModRegistry.ALL_SEGMENT_BLOCKS.stream().map(RegistryObject::get).toArray(Block[]::new);
        event.register((state, level, pos, tint) -> tint == 0 ? handrailColor(state.getValue(EscalatorSegmentBlock.HANDRAIL)) : -1, blocks);
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        int black = handrailColor(DyeColor.BLACK);
        for (RegistryObject<?> item : ModRegistry.ALL_SEGMENT_ITEMS)
            event.register((stack, tint) -> tint == 0 ? black : -1, (net.minecraft.world.level.ItemLike) item.get());
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new EscalatorPonderPlugin());
    }

    private ClientSetup() {}
}
