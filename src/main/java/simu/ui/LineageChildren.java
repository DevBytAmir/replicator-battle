package simu.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Turns a species-to-parent map into a parent-to-children map, with each list in species order. */
final class LineageChildren {

    private LineageChildren() {
    }

    static Map<Integer, List<Integer>> of(Map<Integer, Integer> lineage) {
        Map<Integer, List<Integer>> children = new HashMap<>();
        lineage.forEach((species, parent) -> {
            if (parent >= 0) {
                children.computeIfAbsent(parent, k -> new ArrayList<>()).add(species);
            }
        });
        children.values().forEach(list -> list.sort(null));
        return children;
    }
}
