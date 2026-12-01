package dev.brian.farmhand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.brian.farmhand.ContainerChooser.Candidate;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class ContainerChooserTest {
	private static final double R = 12.0;

	@Test
	void noCandidatesGivesEmpty() {
		assertEquals(OptionalInt.empty(), ContainerChooser.choose(List.of(), R));
	}

	@Test
	void picksTheNearestWithRoom() {
		List<Candidate> c = List.of(new Candidate(1, 49.0, true), new Candidate(2, 9.0, true), new Candidate(3, 25.0, true));
		assertEquals(OptionalInt.of(2), ContainerChooser.choose(c, R));
	}

	@Test
	void skipsFullContainers() {
		List<Candidate> c = List.of(new Candidate(1, 4.0, false), new Candidate(2, 36.0, true));
		assertEquals(OptionalInt.of(2), ContainerChooser.choose(c, R));
	}

	@Test
	void ignoresContainersBeyondTheRadius() {
		List<Candidate> c = List.of(new Candidate(1, R * R + 0.01, true));
		assertEquals(OptionalInt.empty(), ContainerChooser.choose(c, R));
	}

	@Test
	void containerExactlyAtTheRadiusCounts() {
		List<Candidate> c = List.of(new Candidate(1, R * R, true));
		assertEquals(OptionalInt.of(1), ContainerChooser.choose(c, R));
	}

	@Test
	void allFullGivesEmpty() {
		List<Candidate> c = List.of(new Candidate(1, 1.0, false), new Candidate(2, 2.0, false));
		assertEquals(OptionalInt.empty(), ContainerChooser.choose(c, R));
	}

	@Test
	void tieBreaksOnLowestId() {
		List<Candidate> c = List.of(new Candidate(7, 16.0, true), new Candidate(3, 16.0, true));
		assertEquals(OptionalInt.of(3), ContainerChooser.choose(c, R));
	}

	/** A stand-in for ItemStack: an item name (null = empty slot), a count and a max stack size. */
	private record S(String item, int count, int max) {}

	private static final S EMPTY = new S(null, 0, 64);

	private static boolean room(List<S> container, List<S> incoming) {
		return ContainerChooser.hasRoomFor(container, incoming,
			s -> s.item() == null || s.count() <= 0,
			(a, b) -> a.item().equals(b.item()),
			s -> s.max() - s.count());
	}

	@Test
	void partialStacksOfOtherItemsAreNotRoom() {
		List<S> cobble = List.of(new S("cobblestone", 63, 64), new S("cobblestone", 63, 64));
		assertFalse(room(cobble, List.of(new S("bread", 3, 64))));
	}

	@Test
	void anEmptySlotIsRoom() {
		assertTrue(room(List.of(new S("cobblestone", 64, 64), EMPTY), List.of(new S("bread", 3, 64))));
	}

	@Test
	void aSameItemStackWithSpaceIsRoom() {
		assertTrue(room(List.of(new S("bread", 60, 64)), List.of(new S("bread", 3, 64))));
		assertFalse(room(List.of(new S("bread", 64, 64)), List.of(new S("bread", 3, 64))));
	}

	@Test
	void roomForAnyIncomingItemCounts() {
		List<S> c = List.of(new S("bread", 10, 64));
		assertTrue(room(c, List.of(new S("wheat", 2, 64), new S("bread", 1, 64))));
	}

	@Test
	void nothingIncomingNeedsNoRoom() {
		assertFalse(room(List.of(EMPTY), List.of()));
	}
}
