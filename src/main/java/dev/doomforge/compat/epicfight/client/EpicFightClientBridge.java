package dev.doomforge.compat.epicfight.client;

import net.minecraft.client.player.LocalPlayer;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;

/** Client-only calls to Epic Fight. Never reference this class from common code. */
public final class EpicFightClientBridge {
    private EpicFightClientBridge() {
    }

    /** Yaw to treat as "forward": Epic Fight's third-person camera yaw when that camera is active, else player yaw. */
    public static float forwardYaw(LocalPlayer player) {
        EpicFightCameraAPI camera = EpicFightCameraAPI.getInstance();
        return camera.isTPSMode() ? camera.getForwardYRot() : player.getYRot();
    }
}
