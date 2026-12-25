package com.splitmate;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class EqualSplitTest {
    @Test
    void remainderIsDeterministicAndNothingIsLost() {
        var shares = EqualSplit.split(100, List.of("c", "a", "b"));
        assertEquals(Map.of("a", 34L, "b", 33L, "c", 33L), shares);
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> EqualSplit.split(0, List.of("a")));
        assertThrows(IllegalArgumentException.class, () -> EqualSplit.split(10, List.of("a", "a")));
        assertThrows(IllegalArgumentException.class, () -> EqualSplit.split(10, List.of()));
    }
}
