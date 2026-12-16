package dev.simulated_team.simulated.forge.service;

import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.screen.LinkedTypewriterMenuCommon;
import dev.simulated_team.simulated.content.linked_typewriter.LinkedTypewriterMenuImpl;
import dev.simulated_team.simulated.service.SimMenuService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Consumer;

public class ForgeSimMenuService implements SimMenuService {
	@Override
	public <T extends LinkedTypewriterMenuCommon> T getLoaderLinkedTypewriter(final MenuType<?> type, final int id, final Inventory inv, final FriendlyByteBuf extraData) {
		return (T) new LinkedTypewriterMenuImpl(type, id, inv, extraData);
	}

	@Override
	public <T extends LinkedTypewriterMenuCommon> T getLoaderLinkedTypewriter(final MenuType<?> type, final int id, final Inventory inv, final LinkedTypewriterBlockEntity be) {
		return (T) new LinkedTypewriterMenuImpl(type, id, inv, be);
	}

	@Override
	public void openScreen(final ServerPlayer player, final MenuProvider factory, final Consumer<FriendlyByteBuf> extraDataWriter) {
		// 1.20.1: ServerPlayer#openMenu(MenuProvider, Consumer) is 1.21+, NetworkHooks adds the extra data payload
		NetworkHooks.openScreen(player, factory, extraDataWriter);
	}
}
