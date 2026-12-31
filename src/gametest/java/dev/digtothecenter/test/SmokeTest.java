package dev.digtothecenter.test;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.KeyEvent;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import dev.digtothecenter.client.ForgeScreen;

/** Запускает настоящую игру, проходит по основным местам и снимает скриншоты. */
@SuppressWarnings("UnstableApiUsage")
public class SmokeTest implements FabricClientGameTest {
	private static boolean confirm = true;

	@Override
	public void runTest(ClientGameTestContext context) {
		// Мир с модовым измерением считается экспериментальным: подтверждаем предупреждение.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (confirm && (client.screen instanceof ConfirmScreen || client.screen instanceof BackupConfirmScreen)) {
				for (var child : client.screen.children()) {
					if (child instanceof Button button) {
						button.onPress(new KeyEvent(257, 0, 0));
						break;
					}
				}
			}
		});
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			confirm = false;
			game.getClientWorld().waitForChunksRender();
			game.getServer().runCommand("difficulty easy");
			game.getServer().runCommand("gamemode survival @a");
			dtc(game, "start");
			context.waitTicks(200);
			shot(context, game, "01_camp_shaft");
			game.getServer().runCommand("execute as @a at @s run tp @s 0.5 201 5.5 0 5");
			shot(context, game, "02_camp_shop_wheel");

			dtc(game, "money 100000");
			context.waitTicks(20);
			int i = 3;
			for (ForgeScreen.Tab tab : ForgeScreen.Tab.values()) {
				context.runOnClient(client -> ForgeScreen.open(tab));
				context.waitTicks(10);
				context.takeScreenshot(String.format("%02d_forge_%s", i++, tab.name().toLowerCase()));
				context.setScreen(() -> null);
			}

			for (int zone = 0; zone < 6; zone++) {
				dtc(game, "debug zone " + zone);
				shot(context, game, "1" + zone + "_zone");
			}
			dtc(game, "debug gear 4");
			dtc(game, "debug hall 2");
			shot(context, game, "20_hall");
			dtc(game, "debug relic");
			context.waitTicks(30);
			context.takeScreenshot("21_relic");
			context.setScreen(() -> null);
			dtc(game, "debug zone 6");
			context.waitTicks(120);
			context.takeScreenshot("22_boss");
		}
	}

	private static void dtc(TestSingleplayerContext game, String command) {
		game.getServer().runCommand("execute as @a at @s run dtc " + command);
	}

	private static void shot(ClientGameTestContext context, TestSingleplayerContext game, String name) {
		context.waitTicks(40);
		game.getClientWorld().waitForChunksRender();
		context.takeScreenshot(name);
	}
}
