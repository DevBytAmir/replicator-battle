package simu.model;

import java.util.Map;

/**
 * Singleton tracking species ancestry and display colors.
 *
 * See issue #9.
 */
public final class LineageRegistry {

	private static LineageRegistry instance;

	private LineageRegistry() {
		throw new UnsupportedOperationException("Not implemented");
	}

	public static LineageRegistry getInstance() {
		if (instance == null) {
			instance = new LineageRegistry();
		}
		return instance;
	}

	public int registerMutation(int parentSpeciesId) {
		throw new UnsupportedOperationException("Not implemented");
	}

	public int getParentSpeciesId(int speciesId) {
		throw new UnsupportedOperationException("Not implemented");
	}

	public Map<Integer, Integer> getLineageMap() {
		throw new UnsupportedOperationException("Not implemented");
	}
}
