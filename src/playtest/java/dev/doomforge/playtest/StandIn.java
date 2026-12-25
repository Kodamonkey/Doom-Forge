package dev.doomforge.playtest;

import dev.doomforge.rival.Arena;
import dev.doomforge.rival.Guardian;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A husk in the place of a guardian: it remembers which arena it was given. */
final class StandIn extends Husk implements Guardian {
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, "doomforge_playtest");
    static final DeferredHolder<EntityType<?>, EntityType<StandIn>> TYPE = TYPES.register("stand_in",
            () -> EntityType.Builder.<StandIn>of(StandIn::new, MobCategory.MONSTER).sized(0.6F, 1.95F).build("stand_in"));

    volatile Arena arena;

    private StandIn(EntityType<? extends Husk> type, Level level) {
        super(type, level);
    }

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Husk.createAttributes().build()));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(TYPE.get(), HuskRenderer::new));
    }

    @Override
    public void settle(Arena arena) {
        this.arena = arena;
    }

    @Override
    public Arena arena() {
        return arena;
    }
}
