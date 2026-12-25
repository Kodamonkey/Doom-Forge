package dev.doomforge.gear;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own tab in the creative inventory. */
public final class GearTab {
    public static final DeferredRegister<CreativeModeTab> REGISTRY =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DoomForge.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = REGISTRY.register("doomforge",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.doomforge"))
                    .icon(() -> GearItems.VESPERITE_GREATSWORD.get().getDefaultInstance())
                    .displayItems((parameters, output) -> GearItems.REGISTRY.getEntries()
                            .forEach(item -> output.accept(item.get())))
                    .build());

    private GearTab() {
    }
}
