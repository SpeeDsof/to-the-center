package dev.digtothecenter;

import net.fabricmc.api.ModInitializer;

import dev.digtothecenter.data.ModAttachments;

public class DigToTheCenter implements ModInitializer {
	public static final String MOD_ID = "digtothecenter";

	@Override
	public void onInitialize() {
		ModAttachments.initialize();
		MiningHandler.register();
		ModCommands.register();
	}
}
