package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearItems;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What happens in the arena: it reads the panel, brings the enemies of each station and begins it again when the
 * player falls. Runs on the server of a world with one player.
 */
final class ArenaGame {
    private static final int START_Z = -6;
    private static final int FOES_Z = 4;
    /** Blocks between two enemies. */
    private static final int APART = 3;
    private static final int BOOK_SLOT = 8;

    final ServerLevel level;
    final ArenaRoom room;
    /** Its buttons that were down on the last tick. */
    private final Set<ArenaStation> held = EnumSet.noneOf(ArenaStation.class);
    private ArenaStation station = ArenaStation.EMPTY;
    private List<Mob> foes = List.of();
    private boolean won;
    /** The guard was up on the last tick. */
    private boolean guarding;
    /** Whoever falls comes back as somebody new. */
    private ServerPlayer player;

    /** Builds the room there, with the new combat on. */
    ArenaGame(ServerLevel level, BlockPos middle) {
        this.level = level;
        this.room = new ArenaRoom(level, middle);
        level.setDayTime(6000);
        ArenaSettings.newCore(true);
        room.build(ServerConfig.newCore(), Math.round(ClientConfig.impactPause()));
    }

    ArenaStation station() {
        return station;
    }

    List<Mob> foes() {
        return foes;
    }

    void tick(ServerPlayer now) {
        if (now.isDeadOrDying()) {
            return;
        }
        if (now != player) {
            if (player != null && !landHeld()) {
                return;
            }
            player = now;
            begin(station);
        }
        readGuard();
        readButtons();
        readLevers();
        if (!room.inside().contains(player.position())) {
            toStart(); // Over the wall.
        }
        if (!won && !foes.isEmpty() && foes.stream().noneMatch(Mob::isAlive)) {
            won = true;
            player.displayClientMessage(ArenaTexts.beaten(), true);
        }
    }

    /**
     * Whoever comes back to life takes a moment to hold the land around them. Until then Minecraft may put a part of it
     * away with whoever is there: they would not be found now, and would come back from the disk later, as one enemy more.
     */
    private boolean landHeld() {
        return ChunkPos.rangeClosed(new ChunkPos(BlockPos.containing(room.inside().getMinPosition())),
                new ChunkPos(BlockPos.containing(room.inside().getMaxPosition())))
                .allMatch(part -> level.isPositionEntityTicking(part.getWorldPosition()) && level.areEntitiesLoaded(part.toLong()));
    }

    /** With an enemy near, the sword takes that key for the guard: on the panel it presses all the same. */
    private void readGuard() {
        boolean now = CombatAttachments.data(player).guard.held();
        if (now && !guarding && player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit
                && room.onPanel(hit.getBlockPos())) {
            level.getBlockState(hit.getBlockPos()).useWithoutItem(level, player, hit);
        }
        guarding = now;
    }

    private void readButtons() {
        for (ArenaStation each : ArenaStation.values()) {
            if (!room.down(each.button)) {
                held.remove(each);
            } else if (held.add(each)) {
                begin(each);
            }
        }
    }

    private void readLevers() {
        boolean now = room.down(ArenaRoom.NOW_LEVER);
        if (now != ServerConfig.newCore()) {
            ArenaSettings.newCore(now);
            begin(station); // Nobody goes on with a blow that began under the other rules.
            player.displayClientMessage(ArenaTexts.mode(now), true);
        }
        int pause = (int) ArenaRoom.PAUSE_LEVERS.stream().filter(room::down).count();
        if (pause != ClientConfig.impactPause()) {
            ArenaSettings.impactPause(pause);
            player.displayClientMessage(ArenaTexts.pause(pause), true);
        }
    }

    /** From the beginning: the player whole and in their place, and new enemies in front. */
    void begin(ArenaStation next) {
        station = next;
        won = false;
        level.getEntities((Entity) null, room.inside().inflate(2), e -> !(e instanceof Player)).forEach(Entity::discard);
        room.hang(ArenaTexts.board(next, ServerConfig.newCore()));
        Playtest.asNew(player);
        Minecraft.getInstance().execute(() -> Playtest.ownAsNew(Minecraft.getInstance().player));
        player.setGameMode(GameType.ADVENTURE); // Nobody breaks the room.
        player.setRespawnPosition(level.dimension(), room.block(0, 0, START_Z), 0, true, false);
        equip();
        toStart();
        foes = next.foes(level);
        for (int i = 0; i < foes.size(); i++) {
            Mob foe = foes.get(i);
            Vec3 at = room.place(APART * (i - (foes.size() - 1) / 2.0), 0, FOES_Z);
            foe.moveTo(at.x, at.y, at.z, 180, 0);
            foe.setYHeadRot(180);
            foe.setPersistenceRequired();
            level.addFreshEntity(foe);
        }
    }

    private void toStart() {
        Vec3 start = room.place(0, 0, START_Z);
        player.teleportTo(level, start.x, start.y, start.z, 0, 0);
    }

    private void equip() {
        player.getInventory().setItem(0, lasting(GearItems.VESPERITE_SWORD.get()));
        player.setItemSlot(EquipmentSlot.HEAD, lasting(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, lasting(Items.IRON_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, lasting(Items.IRON_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, lasting(Items.IRON_BOOTS));
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, ArenaTexts.questions());
        player.getInventory().setItem(BOOK_SLOT, book);
    }

    private static ItemStack lasting(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
        return stack;
    }
}
