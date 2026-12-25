package com.zamcan.codelab;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChoiceOrderTest {
    @Test public void storesTheDisplayedOrderWithoutChangingAnswerIdentity() {
        for (int size = 2; size <= 5; size++) {
            Set<Integer> slots = new HashSet<>();
            for (int trial = 0; trial < 250; trial++) {
                int[] order = ChoiceOrder.shuffled(size);
                assertArrayEquals(order, ChoiceOrder.restore(ChoiceOrder.encode(order), size));
                for (int i = 0; i < size; i++) if (order[i] == 0) slots.add(i);
            }
            assertEquals(size, slots.size());
        }
        for (String invalid : new String[]{null, "0,0", "1,2", "-1,0", "1", "a,b", "0,1,"})
            assertNull(ChoiceOrder.restore(invalid, 2));
    }

    @Test public void freshRoundHasFiveTopicsAndNoItemFromLastRound() {
        int[] previous = null;
        for (int i = 0; i < 1000; i++) {
            int[] ids = ChoiceOrder.draw(8, 10, previous);
            Set<Integer> topics = new HashSet<>();
            for (int id : ids) {
                assertTrue(id >= 0 && id < 80);
                assertTrue(topics.add(id / 10));
                if (previous != null) for (int old : previous) assertNotEquals(old, id);
            }
            assertEquals(5, topics.size());
            previous = ids;
        }
    }
}
