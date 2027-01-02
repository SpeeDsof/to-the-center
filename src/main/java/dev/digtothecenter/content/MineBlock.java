package dev.digtothecenter.content;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.Zone;

/** Любой блок шахты, который можно выкопать инструментом или способностью. */
public class MineBlock extends Block {
	public enum Kind {
		ROCK, ORE, SHARD, RELIC, CHEST, TNT, HAZARD, CORE, PYLON, VAULT
	}

	private final Kind kind;
	private final Zone zone;
	private final Ore ore;

	public MineBlock(Kind kind, Zone zone, Ore ore, BlockBehaviour.Properties properties) {
		super(properties);
		this.kind = kind;
		this.zone = zone;
		this.ore = ore;
	}

	public Kind kind() {
		return kind;
	}

	/** Только у породы и ловушек, привязанных к зоне. */
	public Zone zone() {
		return zone;
	}

	public Ore ore() {
		return ore;
	}
}
