package dev.simulated_team.simulated.forge.asset;

import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.PackType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Client-only hooks for the player-provided original asset pack.
 */
@Mod.EventBusSubscriber(modid = Simulated.MOD_ID, value = Dist.CLIENT)
public final class AeroAssetClientEvents {
    private static boolean noticeShown;

    private AeroAssetClientEvents() {
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || noticeShown || AeroAssetPackService.isAvailable()) {
            return;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getCurrentServer() != null || !(minecraft.screen instanceof TitleScreen)) {
            return;
        }

        noticeShown = true;
        minecraft.setScreen(new AeroAssetNoticeScreen());
    }

    @Mod.EventBusSubscriber(modid = Simulated.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {
        }

        @SubscribeEvent
        public static void addPackFinders(AddPackFindersEvent event) {
            if (event.getPackType() == PackType.CLIENT_RESOURCES) {
                event.addRepositorySource(new AeroAssetPackSource(FMLPaths.GAMEDIR.get()));
            }
        }
    }
}
