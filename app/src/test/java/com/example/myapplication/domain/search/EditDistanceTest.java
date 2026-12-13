package com.example.myapplication.domain.search;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EditDistanceTest {

    @Test
    public void identicalStrings_areZeroApart() {
        assertEquals(0, EditDistance.between("pump", "pump"));
    }

    @Test
    public void emptyString_distanceIsOtherLength() {
        assertEquals(4, EditDistance.between("", "pump"));
        assertEquals(4, EditDistance.between("pump", ""));
    }

    @Test
    public void singleEdits_areOneApart() {
        assertEquals(1, EditDistance.between("pump", "pumps"));   // insert
        assertEquals(1, EditDistance.between("pump", "pum"));     // delete
        assertEquals(1, EditDistance.between("pump", "pimp"));    // substitute
    }

    @Test
    public void knownExamples() {
        assertEquals(3, EditDistance.between("kitten", "sitting"));
        assertEquals(2, EditDistance.between("hydrolic pump", "hydraulic pump"));  // o->a, insert u
        assertEquals(3, EditDistance.between("hydrolic pmp", "hydraulic pump"));   // plus another u
        // A short prefix is far from the full word, which is why the trie handles prefixes
        assertEquals(11, EditDistance.between("hyd", "hydraulic pump"));
    }

    @Test
    public void isSymmetric() {
        assertEquals(EditDistance.between("valve", "vlave"), EditDistance.between("vlave", "valve"));
    }
}
