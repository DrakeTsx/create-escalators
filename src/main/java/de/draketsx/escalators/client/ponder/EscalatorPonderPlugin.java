package de.draketsx.escalators.client.ponder;

import de.draketsx.escalators.CreateEscalators;
import de.draketsx.escalators.ModRegistry;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Registriert die Ponder-Anleitungen (W-Taste ueber dem Item). */
public class EscalatorPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return CreateEscalators.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        List<ResourceLocation> ids = new ArrayList<>();
        ids.add(ModRegistry.ESCALATOR_DRIVE_ITEM.getId());
        ModRegistry.ALL_SEGMENT_ITEMS.forEach(i -> ids.add(i.getId()));
        ids.add(ModRegistry.PLANNER.getId());
        ids.add(ModRegistry.INDICATOR_ITEM.getId());
        helper.forComponents(ids)
                .addStoryBoard("escalator/building", EscalatorScenes::building)
                .addStoryBoard("escalator/building", EscalatorScenes::tools)
                .addStoryBoard("escalator/rails", EscalatorScenes::rails)
                .addStoryBoard("escalator/shapes", EscalatorScenes::shapes)
                .addStoryBoard("escalator/building", EscalatorScenes::functions)
                .addStoryBoard("escalator/styles", EscalatorScenes::styles);
    }
}
