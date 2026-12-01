package dev.brian.farmhand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Decides how many seeds a farmer should pull back out of a nearby container so it can keep
 * replanting right after it harvests. Pure logic with no Minecraft types, so it is unit-testable.
 *
 * <p>It refills only below {@link #REFILL_BELOW} and tops up to {@link #TARGET} seeds in total. The target
 * never exceeds {@link #COMPOSTER_KEEPS}: vanilla farmers compost wheat and beetroot seeds down to 10 of each
 * type, so topping up any higher would let the composter eat the refill and trigger the next one, draining
 * the chest into bone meal. The target is also below {@link DepositPlanner#SEED_RESERVE}, so refilled seeds
 * are never deposited again. Food that is also plantable (carrots, potatoes) is never pulled; see
 * {@link #isRefillSeed}.
 */
public final class SeedRefill {
	/** Vanilla WorkAtComposter leaves this many of each compostable seed type in a farmer's inventory. */
	public static final int COMPOSTER_KEEPS = 10;
	public static final int REFILL_BELOW = 4;
	public static final int TARGET = COMPOSTER_KEEPS;

	/** One container slot that holds plantable seeds. */
	public record Stack(int index, int count) {}

	public record Take(int slot, int amount) {}

	private SeedRefill() {}

	/** Only plantable seeds that are not villager food are pulled, so a food chest keeps its carrots and potatoes. */
	public static boolean isRefillSeed(boolean plantable, boolean food) {
		return plantable && !food;
	}

	public static List<Take> plan(int seedsHeld, List<Stack> chestSeeds) {
		int held = Math.max(0, seedsHeld);
		if (held >= REFILL_BELOW) return List.of();

		int need = TARGET - held;
		List<Stack> ordered = new ArrayList<>(chestSeeds);
		ordered.sort(Comparator.comparingInt(Stack::index));

		List<Take> takes = new ArrayList<>();
		for (Stack s : ordered) {
			if (need <= 0) break;
			if (s.count() <= 0) continue;
			int take = Math.min(s.count(), need);
			takes.add(new Take(s.index(), take));
			need -= take;
		}
		return takes;
	}
}
