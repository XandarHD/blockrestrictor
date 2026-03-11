package de.xandarhd.util;

import de.xandarhd.config.BlockRestrictorConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockRestrictionHelper {
	private static long nextMessageMillis = 0L;

	private BlockRestrictionHelper() {
	}

	public static boolean isAllowed(Block block) {
		return BlockRestrictorConfig.isBlockAllowed(block);
	}

	public static boolean isAllowed(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return isAllowed(state.getBlock());
	}

	public static void showBlockedMessage(Block block) {
		long now = System.currentTimeMillis();
		if (now < nextMessageMillis) {
			return;
		}
		nextMessageMillis = now + 1200L;

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}

		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		String blockId = id == null ? "unbekannt" : id.toString();
		String prefix = BlockRestrictorConfig.isBlacklistMode() ? "Block gesperrt: " : "Block nicht erlaubt: ";
		minecraft.player.displayClientMessage(Component.literal(prefix + blockId), true);
	}
}
