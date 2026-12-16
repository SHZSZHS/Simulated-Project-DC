package dev.simulated_team.simulated.content.navigation_targets;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import dev.simulated_team.simulated.index.SimDataComponents;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class RecoveryCompassNavigationTarget implements NavigationTarget {
    @Override
    public @Nullable Vec3 getTarget(final NavTableBlockEntity navBE, final ItemStack self) {
        final UUID lastPlayer = self.hasTag() && self.getTag().hasUUID(SimDataComponents.COMPASS_PLACER_UUID)
                ? self.getTag().getUUID(SimDataComponents.COMPASS_PLACER_UUID) : null;
        if (lastPlayer == null) return null;

        GlobalPos lastDeathLocation = readGlobalPos(self);
        final Player player = navBE.getLevel().getPlayerByUUID(lastPlayer);
        if (player != null) {
            final Optional<GlobalPos> death = player.getLastDeathLocation();
            if (death.isEmpty()) {
                removeData(self);
                return null;
            }
            lastDeathLocation = death.get();
            writeGlobalPos(self, lastDeathLocation);
        }

        if (lastDeathLocation == null || !lastDeathLocation.dimension().equals(navBE.getLevel().dimension())) return null;
        return lastDeathLocation.pos().getCenter();
    }

    @Override
    public void onInsert(final ItemStack itemStack, final NavTableBlockEntity be, @Nullable final Player player) {
        if (player == null) return;
        final var tag = itemStack.getOrCreateTag();
        tag.putUUID(SimDataComponents.COMPASS_PLACER_UUID, player.getUUID());
        player.getLastDeathLocation().ifPresent(globalPos -> writeGlobalPos(itemStack, globalPos));
    }

    @Override
    public void onExtract(final ItemStack itemStack, final NavTableBlockEntity be, @Nullable final Player player) {
        removeData(itemStack);
    }

    private static void removeData(final ItemStack stack) {
        if (!stack.hasTag()) return;
        stack.getTag().remove(SimDataComponents.COMPASS_PLACER_UUID);
        stack.getTag().remove(SimDataComponents.LAST_PLAYER_DEATH_LOCATION);
    }

    private static void writeGlobalPos(final ItemStack stack, final GlobalPos pos) {
        final var result = GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos);
        result.result().ifPresent(tag -> stack.getOrCreateTag().put(SimDataComponents.LAST_PLAYER_DEATH_LOCATION, tag));
    }

    private static GlobalPos readGlobalPos(final ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(SimDataComponents.LAST_PLAYER_DEATH_LOCATION)) return null;
        return GlobalPos.CODEC.parse(NbtOps.INSTANCE, stack.getTag().get(SimDataComponents.LAST_PLAYER_DEATH_LOCATION)).result().orElse(null);
    }
}
