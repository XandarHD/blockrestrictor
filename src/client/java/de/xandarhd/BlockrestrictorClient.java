package de.xandarhd;

import com.mojang.blaze3d.platform.InputConstants;
import de.xandarhd.config.BlockRestrictorConfig;
import de.xandarhd.gui.BlockRestrictorHudRenderer;
import de.xandarhd.gui.BlockRestrictorScreen;
import de.xandarhd.util.BlockRestrictionHelper;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public class BlockrestrictorClient implements ClientModInitializer {
	private static final KeyMapping.Category KEY_CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Blockrestrictor.MOD_ID, "general"));

	private static KeyMapping openMenuKey;

	@Override
	public void onInitializeClient() {
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.blockrestrictor.open_menu",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_O,
				KEY_CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.consumeClick()) {
				client.setScreen(new BlockRestrictorScreen(Component.literal("Blockrestrictor"), client.screen));
			}
		});

		HudRenderCallback.EVENT.register(BlockRestrictorHudRenderer::render);

		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (player == null || level == null) {
				return InteractionResult.PASS;
			}

			if (!BlockRestrictorConfig.hasActiveRestrictions()) {
				return InteractionResult.PASS;
			}

			if (BlockRestrictionHelper.isAllowed(level, pos)) {
				return InteractionResult.PASS;
			}

			BlockRestrictionHelper.showBlockedMessage(level.getBlockState(pos).getBlock());
			return InteractionResult.FAIL;
		});
	}
}
