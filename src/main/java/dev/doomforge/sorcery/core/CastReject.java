package dev.doomforge.sorcery.core;

/** Why a cast was refused. Sent by ordinal: only ever append values. */
public enum CastReject { DISABLED, BAD_STATE, BUSY, COOLDOWN, NO_ESSENCE, NOT_CHARGED, NOT_LEARNED, NO_WEAPON }
