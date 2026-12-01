package dev.brian.farmhand;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Picks which nearby container a farmer should deposit into. Pure logic, no Minecraft types. */
public final class ContainerChooser {
	/** {@code distSq} is the squared distance from the farmer to the container. */
	public record Candidate(int id, double distSq, boolean hasRoom) {}

	private ContainerChooser() {}

	/**
	 * Nearest container with room within {@code maxDist} blocks of the farmer ({@code distSq} is measured from
	 * the farmer, not its job site); ties go to the lowest id.
	 */
	public static OptionalInt choose(List<Candidate> candidates, double maxDist) {
		double maxSq = maxDist * maxDist;
		return candidates.stream()
			.filter(c -> c.hasRoom() && c.distSq() <= maxSq)
			.min(Comparator.comparingDouble(Candidate::distSq).thenComparingInt(Candidate::id))
			.map(c -> OptionalInt.of(c.id()))
			.orElse(OptionalInt.empty());
	}

	/**
	 * True if a container with {@code slots} can take at least one of the {@code incoming} stacks: it has an empty
	 * slot, or a slot holding the same item (and components) with space left. A partial stack of some other
	 * item is not room. Generic over the stack type so it is testable without Minecraft.
	 */
	public static <S> boolean hasRoomFor(List<S> slots, List<S> incoming, Predicate<S> isEmpty,
		BiPredicate<S, S> sameItem, ToIntFunction<S> spaceLeft) {
		if (incoming.isEmpty()) return false;
		for (S s : slots) {
			if (isEmpty.test(s)) return true;
			if (spaceLeft.applyAsInt(s) <= 0) continue;
			for (S in : incoming) {
				if (sameItem.test(s, in)) return true;
			}
		}
		return false;
	}
}
