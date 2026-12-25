package dev.doomforge;

import com.mojang.logging.LogUtils;
import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.net.CombatNetwork;
import dev.doomforge.combat.server.ServerCombat;
import dev.doomforge.command.DebugCommand;
import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.compat.epicfight.EpicFightSilencer;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearAttributes;
import dev.doomforge.gear.GearBlocks;
import dev.doomforge.gear.GearItems;
import dev.doomforge.gear.GearMaterials;
import dev.doomforge.gear.GearTab;
import dev.doomforge.gear.VesperiteArmorItem;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityTicker;
import dev.doomforge.mobility.net.MobilityNetwork;
import dev.doomforge.mobility.server.DashInvulnerability;
import dev.doomforge.sorcery.AegisDeflection;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryEntities;
import dev.doomforge.sorcery.SorceryTicker;
import dev.doomforge.sorcery.net.SorceryNetwork;
import dev.doomforge.sorcery.server.AegisDefense;
import dev.doomforge.sorcery.server.ServerFarness;
import dev.doomforge.stamina.Stamina;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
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
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        MobilityAttachments.REGISTRY.register(modBus);
        SorceryAttachments.REGISTRY.register(modBus);
        Stamina.REGISTRY.register(modBus);
        SorceryEntities.REGISTRY.register(modBus);
        CombatAttachments.REGISTRY.register(modBus);
        GearAttributes.REGISTRY.register(modBus);
        GearMaterials.REGISTRY.register(modBus);
        GearBlocks.REGISTRY.register(modBus);
        GearItems.REGISTRY.register(modBus);
        GearTab.REGISTRY.register(modBus);
        modBus.addListener(GearAttributes::addToPlayers);
        modBus.addListener(MobilityNetwork::register);
        modBus.addListener(SorceryNetwork::register);
        modBus.addListener(CombatNetwork::register);
        modBus.addListener(AnimNetwork::register);

        NeoForge.EVENT_BUS.addListener(DebugCommand::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(MobilityTicker::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SorceryTicker::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Stamina::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(ServerCombat::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(VesperiteArmorItem::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, MobilityTicker::onFall);
        NeoForge.EVENT_BUS.addListener(MobilityTicker::onFlyableFall);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, DashInvulnerability::onIncomingDamage);
        EpicFightBridge.registerDodgeWindow(DashInvulnerability::blocks);
        // Farness (4) stops everything that comes from outside, so it goes first.
        EpicFightBridge.registerIncomingFilter("doomforge:farness", 4, ServerFarness::tryBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerFarness::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, FarnessField::onProjectileImpact);
        NeoForge.EVENT_BUS.addListener(FarnessField::onEntityTickPre);
        NeoForge.EVENT_BUS.addListener(FarnessField::onEntityTickPost);
        NeoForge.EVENT_BUS.addListener(ServerFarness::onExplosionKnockback);
        NeoForge.EVENT_BUS.addListener(ServerFarness::onAttack);
        NeoForge.EVENT_BUS.addListener(ServerFarness::onShot);
        NeoForge.EVENT_BUS.addListener(ServerFarness::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(ServerFarness::onStartTracking);
        NeoForge.EVENT_BUS.addListener(ServerFarness::onChangedDimension);
        // The aegis (priority 3) runs before the dash's i-frames (2) and Epic Fight's guard (1).
        EpicFightBridge.registerIncomingFilter("doomforge:aegis", 3, AegisDefense::tryBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AegisDefense::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AegisDeflection::onProjectileImpact);
        EpicFightSilencer.register(() -> ServerConfig.combat().enabled());
    }
}
