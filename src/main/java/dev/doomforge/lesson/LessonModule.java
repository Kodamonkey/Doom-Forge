package dev.doomforge.lesson;

import dev.doomforge.DoomForge;
import dev.doomforge.progress.Forges;
import dev.doomforge.saga.Acts;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What the basics are learnt with: the Mould of the Small Anvil, and trying a node of the tree before buying it. */
public final class LessonModule {
    static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    private LessonModule() {
    }

    /** Called once by {@code DoomForge}, after the places and the saga: what they do at a rest or on a way out goes first. */
    public static void register(IEventBus modBus) {
        Belongings.register();
        LessonView.register();
        Habits.register();
        ATTACHMENTS.register(modBus);
        LessonEntities.REGISTRY.register(modBus);
        modBus.addListener(LessonEntities::onAttributes);
        Lessons.register(NeoForge.EVENT_BUS);
        Acts.listen(Lessons::onAct);
        Forges.onRest(Habits::onRest);
        NeoForge.EVENT_BUS.addListener(Habits::onDeath);
        NeoForge.EVENT_BUS.addListener(Habits::onClone);
    }
}
