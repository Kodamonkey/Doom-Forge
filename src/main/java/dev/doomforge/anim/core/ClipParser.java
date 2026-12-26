package dev.doomforge.anim.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Builds a clip from a plain tree of maps, lists, numbers, strings and booleans, so that the core
 * needs no JSON library. Every error names the field it comes from.
 */
public final class ClipParser {
    private ClipParser() {}

    public static Clip parse(Map<String, ?> root) throws ClipFormatException {
        int length = integer(root.get("length"), "length");
        if (length < 1) throw new ClipFormatException("length: must be at least 1");
        int contact = -1;
        if (root.get("contact") != null) {
            contact = integer(root.get("contact"), "contact");
            if (contact < 0 || contact > length) {
                throw new ClipFormatException("contact: must be between 0 and " + length);
            }
        }
        Layer layer = Layer.byJsonName(string(root.get("layer"), "layer"));
        if (layer == null) throw new ClipFormatException("layer: unknown value '" + root.get("layer") + "'");
        boolean loop = false;
        if (root.get("loop") != null) {
            if (!(root.get("loop") instanceof Boolean value)) {
                throw new ClipFormatException("loop: must be true or false");
            }
            loop = value;
        }
        int loopFrom = 0;
        if (root.get("loop_from") != null) {
            loopFrom = integer(root.get("loop_from"), "loop_from");
            if (!loop) throw new ClipFormatException("loop_from: only for a loop");
            if (loopFrom < 0 || loopFrom >= length) {
                throw new ClipFormatException("loop_from: must be between 0 and " + (length - 1));
            }
        }
        float blend = ClipPlayback.FADE_IN_TICKS;
        if (root.get("blend") != null) {
            blend = number(root.get("blend"), "blend");
            if (blend <= 0 || blend > length) {
                throw new ClipFormatException("blend: must be above 0 and at most " + length);
            }
        }

        Map<Part, Track> parts = new EnumMap<>(Part.class);
        for (Map.Entry<?, ?> entry : optionalObject(root.get("parts"), "parts").entrySet()) {
            String at = "parts." + entry.getKey();
            Part part = Part.byJsonName(String.valueOf(entry.getKey()));
            if (part == null) throw new ClipFormatException(at + ": unknown part");
            Map<?, ?> track = object(entry.getValue(), at);
            parts.put(part, new Track(mode(track.get("mode"), part, at + ".mode"), keyframes(track, length, at)));
        }
        Map<FpPart, Track> firstPerson = new EnumMap<>(FpPart.class);
        for (Map.Entry<?, ?> entry : optionalObject(root.get("first_person"), "first_person").entrySet()) {
            String at = "first_person." + entry.getKey();
            FpPart part = FpPart.byJsonName(String.valueOf(entry.getKey()));
            if (part == null) throw new ClipFormatException(at + ": unknown part");
            Map<?, ?> track = object(entry.getValue(), at);
            if (track.containsKey("mode")) {
                throw new ClipFormatException(at + ".mode: not allowed, first person always adds");
            }
            firstPerson.put(part, new Track(Mode.ADD, keyframes(track, length, at)));
        }
        if (parts.isEmpty() && firstPerson.isEmpty()) {
            throw new ClipFormatException("parts: the clip has no tracks");
        }
        return new Clip(length, contact, layer, loop, loopFrom, blend, parts, firstPerson);
    }

    private static Mode mode(Object value, Part part, String at) throws ClipFormatException {
        if (value == null) return part.defaultMode();
        return switch (string(value, at)) {
            case "add" -> Mode.ADD;
            case "set" -> Mode.SET;
            default -> throw new ClipFormatException(at + ": unknown value '" + value + "'");
        };
    }

    private static List<Keyframe> keyframes(Map<?, ?> track, int length, String trackAt) throws ClipFormatException {
        List<?> list = list(track.get("keyframes"), trackAt + ".keyframes");
        if (list.isEmpty()) throw new ClipFormatException(trackAt + ".keyframes: must not be empty");
        List<Keyframe> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String at = trackAt + ".keyframes[" + i + "]";
            Map<?, ?> key = object(list.get(i), at);
            float tick = number(key.get("tick"), at + ".tick");
            if (tick < 0 || tick > length) {
                throw new ClipFormatException(at + ".tick: must be between 0 and " + length);
            }
            if (i > 0 && tick <= out.get(i - 1).tick()) {
                throw new ClipFormatException(at + ".tick: must be greater than the previous one");
            }
            float[] rot = triple(key.get("rot"), at + ".rot");
            float[] offset = triple(key.get("offset"), at + ".offset");
            out.add(new Keyframe(tick, new PartPose(rot[0], rot[1], rot[2], offset[0], offset[1], offset[2]),
                    ease(key.get("ease"), at + ".ease")));
        }
        return out;
    }

    private static Ease ease(Object value, String at) throws ClipFormatException {
        if (value == null) return Ease.LINEAR;
        Ease ease = Ease.byName(string(value, at));
        if (ease == null) throw new ClipFormatException(at + ": unknown value '" + value + "'");
        return ease;
    }

    private static float[] triple(Object value, String at) throws ClipFormatException {
        float[] out = new float[3];
        if (value == null) return out;
        List<?> list = list(value, at);
        if (list.size() != 3) throw new ClipFormatException(at + ": must have 3 numbers");
        for (int i = 0; i < 3; i++) out[i] = number(list.get(i), at + "[" + i + "]");
        return out;
    }

    private static int integer(Object value, String at) throws ClipFormatException {
        if (!(value instanceof Number n)) throw new ClipFormatException(at + ": must be a whole number");
        double d = n.doubleValue();
        if (d != (int) d) throw new ClipFormatException(at + ": must be a whole number");
        return (int) d;
    }

    private static float number(Object value, String at) throws ClipFormatException {
        if (!(value instanceof Number n)) throw new ClipFormatException(at + ": must be a number");
        float f = n.floatValue();
        if (!Float.isFinite(f)) throw new ClipFormatException(at + ": must be a finite number");
        return f;
    }

    private static String string(Object value, String at) throws ClipFormatException {
        if (!(value instanceof String s)) throw new ClipFormatException(at + ": must be a text");
        return s;
    }

    private static List<?> list(Object value, String at) throws ClipFormatException {
        if (!(value instanceof List<?> l)) throw new ClipFormatException(at + ": must be a list");
        return l;
    }

    private static Map<?, ?> object(Object value, String at) throws ClipFormatException {
        if (!(value instanceof Map<?, ?> m)) throw new ClipFormatException(at + ": must be an object");
        return m;
    }

    private static Map<?, ?> optionalObject(Object value, String at) throws ClipFormatException {
        return value == null ? Map.of() : object(value, at);
    }
}
