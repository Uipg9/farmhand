package dev.brian.farmhand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.brian.farmhand.DepositPlanner.ItemClass;
import dev.brian.farmhand.DepositPlanner.Slot;
import dev.brian.farmhand.SeedRefill.Stack;
import dev.brian.farmhand.SeedRefill.Take;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeedRefillTest {
	private static final int TARGET = SeedRefill.TARGET;
	private static final int BELOW = SeedRefill.REFILL_BELOW;

	@Test
	void thresholdsAreOrderedAndNeverFeedTheComposterOrTheDeposit() {
		assertTrue(BELOW > 0 && BELOW < TARGET, "refill threshold must sit below the target (hysteresis)");
		assertTrue(TARGET <= SeedRefill.COMPOSTER_KEEPS, "refilled seeds must never be above what the composter leaves alone");
		assertTrue(TARGET <= DepositPlanner.SEED_RESERVE, "refilled seeds must never count as surplus to deposit");
	}

	/**
	 * Vanilla WorkAtComposter: per visit, composts wheat/beetroot seeds down to 10 of each type, at most 20
	 * items in total. Refill and composting must not form a loop that drains the chest into bone meal.
	 */
	@Test
	void refillAndComposterNeverDrainTheChest() {
		int chest = 10_000;
		int held = 0;
		int pulled = 0;
		for (int round = 0; round < 1000; round++) {
			int taken = 0;
			for (Take t : SeedRefill.plan(held, List.of(new Stack(0, chest)))) taken += t.amount();
			chest -= taken;
			pulled += taken;
			held += taken;
			held -= Math.min(20, Math.max(0, held - 10));
		}
		assertTrue(pulled <= TARGET, "chest drained by refill/compost loop: pulled " + pulled + " seeds");
	}

	@Test
	void foodSeedsAreNeverPulled() {
		assertTrue(SeedRefill.isRefillSeed(true, false), "plain seeds are refilled");
		assertTrue(!SeedRefill.isRefillSeed(true, true), "carrots/potatoes are food and must stay in the food chest");
		assertTrue(!SeedRefill.isRefillSeed(false, false), "non-plantables are never refilled");
	}

	@Test
	void farmerWithEnoughSeedsTakesNothing() {
		assertTrue(SeedRefill.plan(BELOW, List.of(new Stack(0, 100))).isEmpty());
		assertTrue(SeedRefill.plan(TARGET, List.of(new Stack(0, 100))).isEmpty());
	}

	@Test
	void emptyHandedFarmerTopsUpToTarget() {
		assertEquals(List.of(new Take(0, TARGET)), SeedRefill.plan(0, List.of(new Stack(0, 200))));
	}

	@Test
	void takesOnlyWhatIsMissing() {
		assertEquals(List.of(new Take(3, TARGET - 2)), SeedRefill.plan(2, List.of(new Stack(3, 200))));
	}

	@Test
	void justBelowTheThresholdStillRefills() {
		assertEquals(List.of(new Take(0, TARGET - (BELOW - 1))), SeedRefill.plan(BELOW - 1, List.of(new Stack(0, 200))));
	}

	@Test
	void spansSeveralChestStacksInSlotOrder() {
		List<Stack> chest = List.of(new Stack(5, 20), new Stack(2, 3), new Stack(9, 64));
		// Slot order 2, 5, 9: 3 + (TARGET - 3).
		assertEquals(List.of(new Take(2, 3), new Take(5, TARGET - 3)), SeedRefill.plan(0, chest));
	}

	@Test
	void takesEverythingWhenTheChestHasLessThanNeeded() {
		assertEquals(List.of(new Take(1, 5), new Take(4, 3)), SeedRefill.plan(0, List.of(new Stack(4, 3), new Stack(1, 5))));
	}

	@Test
	void emptyChestGivesNothing() {
		assertTrue(SeedRefill.plan(0, List.of()).isEmpty());
	}

	@Test
	void ignoresZeroAndNegativeStacks() {
		assertEquals(List.of(new Take(2, 5)), SeedRefill.plan(0, List.of(new Stack(0, 0), new Stack(1, -4), new Stack(2, 5))));
	}

	@Test
	void negativeHeldCountIsTreatedAsZero() {
		assertEquals(List.of(new Take(0, TARGET)), SeedRefill.plan(-3, List.of(new Stack(0, 200))));
	}

	@Test
	void aToppedUpFarmerIsNotAskedToDepositTheSameSeedsAgain() {
		// After a refill the farmer holds TARGET seeds: the deposit planner must leave them alone.
		assertTrue(DepositPlanner.plan(List.of(new Slot(0, ItemClass.SEED, TARGET, 0))).isEmpty());
	}
}
