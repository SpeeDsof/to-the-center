package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Неизменяемые данные одного игрока. Все бонусы считаются здесь, чтобы клиент и сервер видели одно и то же. */
public record PlayerData(long money, long earned, long xp, int level, long blocksMined,
		long bagCount, long bagValue, int tool, List<Integer> upgrades,
		long skills, int artifacts, int prestige, int era, List<Long> contractData, int contractsDone) {
	public static final int MAX_LEVEL = 500;
	public static final PlayerData NEW = new PlayerData(0, 0, 0, 1, 0, 0, 0, 0, List.of(), 0, 0, 0, 0, List.of(), 0);

	public PlayerData {
		money = Math.max(0, money);
		level = Math.clamp(level, 1, MAX_LEVEL);
		tool = Math.clamp(tool, 0, ToolTier.values().length - 1);
		upgrades = List.copyOf(upgrades);
		contractData = List.copyOf(contractData);
	}

	public int upgrade(Upgrade u) {
		return u.ordinal() < upgrades.size() ? upgrades.get(u.ordinal()) : 0;
	}

	public boolean has(Skill skill) {
		return (skills & skill.bit()) != 0;
	}

	public boolean has(Artifact artifact) {
		return (artifacts & artifact.bit()) != 0;
	}

	private double bonus(Skill skill, double amount) {
		return has(skill) ? amount : 0;
	}

	private double bonus(Artifact artifact, double amount) {
		return has(artifact) ? amount : 0;
	}

	public long capacity() {
		long l = upgrade(Upgrade.BACKPACK);
		double k = 1 + bonus(Skill.POCKETS, 0.4) + bonus(Artifact.LEATHER_SACK, 0.15);
		return Math.round((150 + 100 * l + 30 * l * l) * k);
	}

	public double multiplier() {
		double add = 1 + 0.25 * upgrade(Upgrade.INCOME) + 0.02 * (level - 1) + bonus(Skill.BARGAIN, 0.15)
				+ bonus(Artifact.FOSSIL, 0.05) + bonus(Artifact.AMBER, 0.12) + bonus(Artifact.GOLDEN_IDOL, 0.25)
				+ bonus(Artifact.EARTH_HEART, 0.5);
		return add * (1 + bonus(Skill.TYCOON, 0.35)) * (1 + 0.5 * prestige);
	}

	/** Прибавка к скорости ломания: 0.3 означает +30%. */
	public double powerBonus() {
		return 0.2 * upgrade(Upgrade.POWER) + bonus(Skill.GRIP, 0.2) + bonus(Artifact.RUSTY_GEAR, 0.08)
				+ bonus(Artifact.METEORITE, 0.2);
	}

	public double speedBonus() {
		return 0.06 * upgrade(Upgrade.SPEED) + bonus(Skill.LIGHT_FEET, 0.15) + bonus(Artifact.OLD_LANTERN, 0.08);
	}

	public double luckChance() {
		return 0.02 * upgrade(Upgrade.LUCK) + bonus(Artifact.LUCKY_COIN, 0.02);
	}

	public double cooldownFactor() {
		return 1 - bonus(Skill.COOLDOWN, 0.2) - bonus(Artifact.CLOCKWORK, 0.1);
	}

	public double damageFactor() {
		return 1 - bonus(Skill.IRONSKIN, 0.35) - bonus(Artifact.MINER_HELMET, 0.1);
	}

	/** Насколько замедляется нагрев. */
	public int heatShield() {
		return upgrade(Upgrade.SUIT) + (has(Skill.HEATPROOF) ? 2 : 0) + (has(Artifact.DRAGON_SCALE) ? 1 : 0);
	}

	// ---- очки навыков ----

	public int skillPoints() {
		int spent = 0;
		for (Skill s : Skill.values()) {
			if (has(s)) {
				spent += s.cost;
			}
		}
		return level - 1 + contractsDone - spent;
	}

	public boolean canLearn(Skill skill) {
		if (has(skill) || skillPoints() < skill.cost) {
			return false;
		}
		Skill[] parents = skill.parents();
		for (Skill parent : parents) {
			if (has(parent)) {
				return true;
			}
		}
		return parents.length == 0;
	}

	public static long xpToNextLevel(int level) {
		return Math.round(50 * Math.pow(Math.max(1, level), 1.5));
	}

	/** Учитывает сломанные блоки: опыт и счётчик. */
	public PlayerData mined(long blocks, long gainedXp) {
		long newXp = xp + Math.max(0, gainedXp);
		int newLevel = level;
		while (newLevel < MAX_LEVEL && newXp >= xpToNextLevel(newLevel)) {
			newXp -= xpToNextLevel(newLevel);
			newLevel++;
		}
		if (newLevel == MAX_LEVEL) {
			newXp = 0;
		}
		Edit e = edit();
		e.xp = newXp;
		e.level = newLevel;
		e.blocksMined += blocks;
		return e.build();
	}

	/** Кладёт в рюкзак столько, сколько влезает; ценность — пропорционально. */
	public PlayerData store(long count, long value) {
		long fits = Math.min(count, Math.max(0, capacity() - bagCount));
		if (fits <= 0) {
			return this;
		}
		Edit e = edit();
		e.bagCount += fits;
		e.bagValue += fits == count ? value : value * fits / count;
		return e.build();
	}

	public PlayerData emptyBag() {
		Edit e = edit();
		e.bagCount = 0;
		e.bagValue = 0;
		return e.build();
	}

	public PlayerData withMoney(long newMoney) {
		Edit e = edit();
		e.money = newMoney;
		return e.build();
	}

	public PlayerData addEarned(long amount) {
		Edit e = edit();
		e.earned += amount;
		return e.build();
	}

	public PlayerData withTool(int newTool) {
		Edit e = edit();
		e.tool = newTool;
		return e.build();
	}

	public PlayerData levelUp(Upgrade u) {
		List<Integer> copy = new ArrayList<>(upgrades);
		copy.addAll(Collections.nCopies(Math.max(0, Upgrade.values().length - copy.size()), 0));
		copy.set(u.ordinal(), copy.get(u.ordinal()) + 1);
		Edit e = edit();
		e.upgrades = copy;
		return e.build();
	}

	public PlayerData learn(Skill skill) {
		if (!canLearn(skill)) {
			return this;
		}
		Edit e = edit();
		e.skills |= skill.bit();
		return e.build();
	}

	public PlayerData forgetSkills() {
		Edit e = edit();
		e.skills = 0;
		return e.build();
	}

	public PlayerData addArtifact(Artifact artifact) {
		Edit e = edit();
		e.artifacts |= artifact.bit();
		return e.build();
	}

	/** Новая эпоха: деньги, инструменты и улучшения сгорают, опыт, навыки и артефакты остаются. */
	public PlayerData reborn(int newEra) {
		Edit e = edit();
		e.prestige += Math.max(0, newEra - era);
		e.era = newEra;
		e.money = 0;
		e.bagCount = 0;
		e.bagValue = 0;
		e.tool = 0;
		e.upgrades = List.of();
		e.contractData = List.of();
		return e.build();
	}

	/** Новичок в уже перерождённом мире начинает с текущей эпохи без бонуса. */
	public PlayerData joinEra(int newEra) {
		Edit e = edit();
		e.era = newEra;
		return e.build();
	}

	// ---- задания ----

	public List<Contract> contracts() {
		List<Contract> result = new ArrayList<>();
		for (int i = 0; i + 3 < contractData.size(); i += 4) {
			int type = (int) Math.clamp(contractData.get(i), 0, Contract.Type.values().length - 1);
			result.add(new Contract(Contract.Type.values()[type], contractData.get(i + 1), contractData.get(i + 2),
					contractData.get(i + 3)));
		}
		return result;
	}

	public PlayerData withContracts(List<Contract> list, int done) {
		List<Long> data = new ArrayList<>();
		for (Contract c : list) {
			data.add((long) c.type().ordinal());
			data.add(c.target());
			data.add(c.progress());
			data.add(c.reward());
		}
		Edit e = edit();
		e.contractData = data;
		e.contractsDone = done;
		return e.build();
	}

	private Edit edit() {
		return new Edit(this);
	}

	private static final class Edit {
		long money, earned, xp, blocksMined, bagCount, bagValue, skills;
		int level, tool, artifacts, prestige, era, contractsDone;
		List<Integer> upgrades;
		List<Long> contractData;

		Edit(PlayerData d) {
			money = d.money;
			earned = d.earned;
			xp = d.xp;
			level = d.level;
			blocksMined = d.blocksMined;
			bagCount = d.bagCount;
			bagValue = d.bagValue;
			tool = d.tool;
			upgrades = d.upgrades;
			skills = d.skills;
			artifacts = d.artifacts;
			prestige = d.prestige;
			era = d.era;
			contractData = d.contractData;
			contractsDone = d.contractsDone;
		}

		PlayerData build() {
			return new PlayerData(money, earned, xp, level, blocksMined, bagCount, bagValue, tool, upgrades,
					skills, artifacts, prestige, era, contractData, contractsDone);
		}
	}
}
