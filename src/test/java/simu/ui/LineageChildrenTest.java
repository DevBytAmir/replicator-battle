package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LineageChildrenTest {

    @Test
    void childrenAreGroupedUnderTheirParentInSpeciesOrder() {
        Map<Integer, List<Integer>> children = LineageChildren.of(Map.of(0, -1, 3, 0, 1, 0, 2, 1, 4, 1));

        assertEquals(List.of(1, 3), children.get(0));
        assertEquals(List.of(2, 4), children.get(1));
    }

    @Test
    void speciesWithNoChildrenHaveNoEntryAndTheSeedIsNobodysChild() {
        Map<Integer, List<Integer>> children = LineageChildren.of(Map.of(0, -1, 1, 0));

        assertNull(children.get(1));
        assertEquals(1, children.size());
    }

    @Test
    void anEmptyLineageHasNoChildren() {
        assertEquals(Map.of(), LineageChildren.of(Map.of()));
    }
}
