package dev.digtothecenter.core;

/** Цена в кузнице: монеты и до одного вида руды (ore == null — только монеты). */
public record Cost(long coins, Ore ore, int count) {
}
