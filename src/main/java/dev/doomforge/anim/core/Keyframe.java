package dev.doomforge.anim.core;

/** A pose at a tick of the clip. {@code ease} shapes the stretch that arrives at this keyframe. */
public record Keyframe(float tick, PartPose pose, Ease ease) {}
