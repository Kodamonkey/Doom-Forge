package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClipParserTest {
    static final String FULL = """
        {"length": 8, "contact": 3, "layer": "upper", "loop": false,
         "parts": {
           "right_arm": {"keyframes": [{"tick": 0, "rot": [-130, 35, 25], "ease": "ease_out"},
                                       {"tick": 3, "rot": [-90, 0, 10], "offset": [1, 2, 3]}]},
           "body": {"mode": "set", "keyframes": [{"tick": 0}]}},
         "first_person": {"item": {"keyframes": [{"tick": 2, "rot": [20, 0, 0]}]}}}
        """;
    @Test void parsesFullClip() throws Exception {
        Clip c = ClipParser.parse(TestJson.parse(FULL));
        assertEquals(8, c.lengthTicks()); assertEquals(3, c.contactTick()); assertEquals(Layer.UPPER, c.layer());
        Track arm = c.parts().get(Part.RIGHT_ARM);
        assertEquals(Mode.SET, arm.mode());
        assertEquals(Ease.EASE_OUT, arm.keyframes().get(0).ease());
        assertEquals(new PartPose(-90, 0, 10, 1, 2, 3), arm.keyframes().get(1).pose());
        assertEquals(Mode.SET, c.parts().get(Part.BODY).mode());
        assertEquals(PartPose.ZERO, c.parts().get(Part.BODY).keyframes().get(0).pose());
        assertEquals(20f, c.firstPerson().get(FpPart.ITEM).keyframes().get(0).pose().rotX(), 1e-6);
    }
    @Test void optionalFieldsDefault() throws Exception {
        Clip c = ClipParser.parse(TestJson.parse("""
            {"length": 4, "layer": "arms", "parts": {"head": {"keyframes": [{"tick": 1}]}}}"""));
        assertEquals(-1, c.contactTick()); assertFalse(c.loop());
        assertEquals(Mode.ADD, c.parts().get(Part.HEAD).mode());
        assertEquals(Ease.LINEAR, c.parts().get(Part.HEAD).keyframes().get(0).ease());
    }
    @Test void aLoopMayHaveAnEntry() throws Exception {
        String head = "\"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}";
        assertEquals(3, ClipParser.parse(TestJson.parse(
                "{\"length\": 8, \"layer\": \"upper\", \"loop\": true, \"loop_from\": 3, " + head)).loopFrom());
        assertEquals(0, ClipParser.parse(TestJson.parse(
                "{\"length\": 8, \"layer\": \"upper\", \"loop\": true, " + head)).loopFrom());
    }
    @Test void aClipMaySayHowLongItBlends() throws Exception {
        String head = "\"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}";
        assertEquals(2.5f, ClipParser.parse(TestJson.parse("{\"length\": 8, \"layer\": \"full\", \"blend\": 2.5, " + head)).blendTicks());
        assertEquals(1f, ClipParser.parse(TestJson.parse("{\"length\": 8, \"layer\": \"full\", " + head)).blendTicks());
        for (String wrong : new String[] {"0", "9", "true"}) {
            assertThrows(ClipFormatException.class, () -> ClipParser.parse(TestJson.parse(
                    "{\"length\": 8, \"layer\": \"full\", \"blend\": " + wrong + ", " + head)), wrong);
        }
    }
    @ParameterizedTest
    @ValueSource(strings = {
        "{\"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",                     // no length
        "{\"length\": 0, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",      // length 0
        "{\"length\": 2.5, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",    // not integer
        "{\"length\": 8, \"contact\": 9, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"legs\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"tail\": {\"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": []}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 2}, {\"tick\": 2}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 9}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0, \"rot\": [1, 2]}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0, \"rot\": [1, \"x\", 2]}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0, \"ease\": \"bounce\"}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"mode\": \"blend\", \"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"first_person\": {\"item\": {\"mode\": \"add\", \"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"loop\": true, \"loop_from\": 8, \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"upper\", \"loop_from\": 3, \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",
        "{\"length\": 8, \"layer\": \"upper\"}"                                                                 // no tracks
    })
    void rejectsMalformed(String json) { assertThrows(ClipFormatException.class, () -> ClipParser.parse(TestJson.parse(json))); }
}
