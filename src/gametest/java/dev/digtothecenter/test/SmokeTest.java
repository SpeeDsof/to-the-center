package dev.digtothecenter.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import dev.digtothecenter.client.ForgeScreen;

/** Запускает настоящую игру, проходит по основным местам и снимает скриншоты. */
@SuppressWarnings("UnstableApiUsage")
public class SmokeTest implements FabricClientGameTest {
	private static volatile boolean loaded;

	@Override
	public void runTest(ClientGameTestContext context) {
		watchdog();
		// На программном рендере сервер вечно «отстаёт» и не грузит чанки. Пока мир
		// загружается, даём ему длинный тик.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> server.tickRateManager().setTickRate(4));
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			loaded = true;
			game.getServer().runCommand("tick rate 20");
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

	/** Если мир не загрузился за 40 секунд, печатает стеки потоков в лог. */
	private static void watchdog() {
		Thread thread = new Thread(() -> {
			try {
				Thread.sleep(40_000);
			} catch (InterruptedException e) {
				return;
			}
			if (loaded) {
				return;
			}
			Thread.getAllStackTraces().forEach((t, stack) -> {
				if (t.getName().contains("Server") || t.getName().contains("Worker") || t.getName().contains("Render")) {
					System.out.println("WATCHDOG thread " + t.getName() + " " + t.getState());
					for (int i = 0; i < Math.min(25, stack.length); i++) {
						System.out.println("WATCHDOG   " + stack[i]);
					}
				}
			});
		});
		thread.setDaemon(true);
		thread.start();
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
