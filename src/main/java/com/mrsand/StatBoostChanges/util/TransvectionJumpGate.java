package com.mrsand.StatBoostChanges.util;

/**
 * Double-tap Space toggles transvection. That gesture must not also jump.
 * Suppress Legends/vanilla jump for a brief window after the tap: hover-off
 * restores acrobatics later, and Legends then consumes leftover jump {@code pressTime}.
 */
public final class TransvectionJumpGate {

	/** Covers packet hover-off plus Legends leap check after acrobatics returns. */
	private static final long SUPPRESS_MS = 500L;

	private static long suppressUntilMs;

	private TransvectionJumpGate() {}

	public static void suppressUntilJumpRelease() {
		suppressUntilMs = System.currentTimeMillis() + SUPPRESS_MS;
	}

	public static boolean shouldSuppressJump() {
		return System.currentTimeMillis() < suppressUntilMs;
	}
}
