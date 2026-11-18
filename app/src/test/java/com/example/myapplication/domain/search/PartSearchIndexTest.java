package com.example.myapplication.domain.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.data.ItemDB;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class PartSearchIndexTest {

    private PartSearchIndex index;

    private static ItemDB part(int id, String partNumber, String name) {
        ItemDB p = new ItemDB(partNumber, name, 1, "C3");
        p.id = id;
        return p;
    }

    @Before
    public void setUp() {
        List<ItemDB> parts = new ArrayList<>();
        parts.add(part(1, "HYD-4471", "Hydraulic Pump"));
        parts.add(part(2, "HYD-4480", "Hydraulic Filter"));
        parts.add(part(3, "HSE-0100", "Hose Clamp"));
        parts.add(part(4, "PMP-0002", "Fuel Pump"));
        ItemDB removed = part(5, "OLD-0001", "Hydraulic Gasket");
        removed.active = false;
        parts.add(removed);
        index = new PartSearchIndex(parts);
    }

    private List<Integer> ids(String query) {
        List<Integer> ids = new ArrayList<>();
        for (ItemDB p : index.search(query)) ids.add(p.id);
        return ids;
    }

    @Test
    public void prefixOfName_findsParts() {
        List<Integer> found = ids("hyd");
        assertTrue(found.contains(1));
        assertTrue(found.contains(2));
    }

    /** The original search was case-sensitive; this must find it anyway. */
    @Test
    public void search_ignoresCaseAndExtraSpaces() {
        assertEquals(ids("hydraulic pump"), ids("  HYDRAULIC   Pump "));
        assertEquals(1, (int) ids("HYDRAULIC PUMP").get(0));
    }

    @Test
    public void wordInsideName_findsPart() {
        List<Integer> found = ids("pump");
        assertTrue(found.contains(1));
        assertTrue(found.contains(4));
    }

    @Test
    public void partNumberPrefix_findsPart() {
        assertEquals(1, (int) ids("hyd-447").get(0));
    }

    @Test
    public void typo_stillFindsPart() {
        assertEquals(1, (int) ids("hydrolic pump").get(0));   // 2 edits from "hydraulic pump"
        assertTrue(ids("hydrolic").contains(1));              // a misspelled single word works too
    }

    @Test
    public void exactMatch_ranksFirst() {
        assertEquals(4, (int) ids("fuel pump").get(0));
    }

    /** The original showed "Item Not Found" for an empty box. */
    @Test
    public void emptyQuery_returnsNothing() {
        assertTrue(ids("").isEmpty());
        assertTrue(ids("   ").isEmpty());
        assertTrue(index.search(null).isEmpty());
    }

    @Test
    public void inactiveParts_areNotIndexed() {
        assertTrue(!ids("gasket").contains(5));
    }

    @Test
    public void unrelatedQuery_findsNothing() {
        assertTrue(ids("zzzzzz").isEmpty());
    }
}
