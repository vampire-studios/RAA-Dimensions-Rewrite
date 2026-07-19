package net.vampirestudios.geogenesis_dimensions.material;

/** The material indices a single dimension claimed. */
public record MaterialAssignment(int[] stoneIndices, int[] woodIndices, int[] leavesIndices, int[][] leavesByWood) {

	public int stone(int i) {
		return stoneIndices[Math.floorMod(i, stoneIndices.length)];
	}

	public int wood(int i) {
		return woodIndices[Math.floorMod(i, woodIndices.length)];
	}

	public int leaves(int i) {
		return leavesIndices[Math.floorMod(i, leavesIndices.length)];
	}

	public int[] leavesForWood(int i) {
		return leavesByWood[Math.floorMod(i, leavesByWood.length)];
	}

	public int leafVariantCount(int woodIndex) {
		return leavesForWood(woodIndex).length;
	}

	public int primaryStone() {
		return stoneIndices[0];
	}

	public int deepStone() {
		return stoneIndices[Math.min(1, stoneIndices.length - 1)];
	}

	public int accentStone(int i) {
		int accentCount = Math.max(1, stoneIndices.length - 2);
		return stoneIndices[2 + Math.floorMod(i, accentCount)];
	}

	public boolean hasAccentStones() {
		return stoneIndices.length > 2;
	}

	public int primaryWood() {
		return woodIndices[0];
	}

	public int primaryLeaves() {
		return leavesByWood[0][0];
	}
}
