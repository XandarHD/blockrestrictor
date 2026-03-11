package de.xandarhd;

import de.xandarhd.config.BlockRestrictorConfig;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Blockrestrictor implements ModInitializer {
	public static final String MOD_ID = "blockrestrictor";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		BlockRestrictorConfig.load();
		LOGGER.info("Blockrestrictor initialized");
	}
}
