package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class LineageRegistryTest {

    private final LineageRegistry registry =
        LineageRegistry.getInstance();

    @Test
    void seedSpeciesHasNoParent() {
        assertEquals(-1, registry.getParentSpeciesId(0));
        assertNotNull(registry.getColor(0));
    }

    @Test
    void threeMutationsCreateCorrectLineageChain() {

        int species1 = registry.registerMutation(0);
        int species2 = registry.registerMutation(species1);
        int species3 = registry.registerMutation(species2);

        // Check the ancestry chain.
        assertEquals(species2,
            registry.getParentSpeciesId(species3));

        assertEquals(species1,
            registry.getParentSpeciesId(species2));

        assertEquals(0,
            registry.getParentSpeciesId(species1));

        assertEquals(-1,
            registry.getParentSpeciesId(0));

        // Every species receives a color.
        assertNotNull(registry.getColor(species1));
        assertNotNull(registry.getColor(species2));
        assertNotNull(registry.getColor(species3));

        // All species IDs are unique.
        assertTrue(species1 != species2);
        assertTrue(species2 != species3);
        assertTrue(species1 != species3);
    }

    @Test
    void lineageMapCannotBeModifiedExternally() {

        Map<Integer, Integer> lineage =
            registry.getLineageMap();

        assertThrows(
            UnsupportedOperationException.class,
            () -> lineage.put(999999, 0)
        );
    }

    @Test
    void unknownSpeciesIsRejected() {

        assertThrows(
            IllegalArgumentException.class,
            () -> registry.getParentSpeciesId(999999)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> registry.getColor(999999)
        );
    }

    @Test
    void childColorIsDerivedFromParentWithAShiftedHue() {
        int parent = registry.registerMutation(0);
        int child = registry.registerMutation(parent);

        String parentColor = registry.getColor(parent);
        String childColor = registry.getColor(child);

        assertTrue(childColor.matches("#[0-9A-F]{6}"));
        assertTrue(!parentColor.equals(childColor));
    }

    @Test
    void siblingsGetDifferentColors() {
        int first = registry.registerMutation(0);
        int second = registry.registerMutation(0);

        assertTrue(!registry.getColor(first).equals(registry.getColor(second)));
    }

    @Test
    void resetKeepsOnlyTheSeedSpecies() {
        try {
            registry.registerMutation(0);
            String seedColor = registry.getColor(0);

            registry.reset();

            assertEquals(1, registry.getLineageMap().size());
            assertEquals(seedColor, registry.getColor(0));
            assertEquals(1, registry.getNextSpeciesId());
        } finally {
            registry.reset();
        }
    }

    @Test
    void restoreReplacesTheWholeRegistry() {
        try {
            registry.restore(Map.of(0, -1, 5, 0), Map.of(0, "#000000", 5, "#FFFFFF"), 6);

            assertEquals(Map.of(0, -1, 5, 0), registry.getLineageMap());
            assertEquals("#FFFFFF", registry.getColor(5));
            assertEquals(6, registry.getNextSpeciesId());
        } finally {
            registry.reset();
        }
    }
}
