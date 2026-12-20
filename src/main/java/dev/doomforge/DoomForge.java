package dev.doomforge;

import com.mojang.logging.LogUtils;
import dev.doomforge.command.DebugCommand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(DoomForge.MOD_ID)
public class DoomForge {
    public static final String MOD_ID = "doomforge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DoomForge(IEventBus modBus, ModContainer container) {
        NeoForge.EVENT_BUS.addListener(DebugCommand::onRegisterCommands);
    }
}
