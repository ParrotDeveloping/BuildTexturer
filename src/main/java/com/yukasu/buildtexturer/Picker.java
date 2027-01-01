package com.yukasu.buildtexturer;

import java.util.random.RandomGenerator;

/** Weighted random choice that can keep one slot from coming up too often in a row. */
public final class Picker {
	private static final int MAX_RUN = 2;
	private int last = -1;
	private int run;

	/** Records the slot that was really used. */
	public void used(int slot) {
		this.run = slot == this.last ? this.run + 1 : 1;
		this.last = slot;
	}

	/** Picks an index with a weight above 0, or -1 if there is none. */
	public int next(int[] weights, boolean avoidRepeats, RandomGenerator random) {
		int total = 0;
		for (int weight : weights) {
			total += weight;
		}
		if (total == 0) {
			return -1;
		}
		boolean skipLast = avoidRepeats && this.run >= MAX_RUN && total > weights[this.last];
		int roll = random.nextInt(skipLast ? total - weights[this.last] : total);
		for (int i = 0; i < weights.length; i++) {
			if (skipLast && i == this.last) {
				continue;
			}
			roll -= weights[i];
			if (roll < 0) {
				return i;
			}
		}
		throw new IllegalStateException();
	}
}
