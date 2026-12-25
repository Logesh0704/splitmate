package com.splitmate;

import java.util.*;

public final class EqualSplit {
    private EqualSplit() {}

    /** Leftover minor units go one each to the lowest member IDs, so results are deterministic. */
    public static SortedMap<String, Long> split(long totalMinor, Collection<String> memberIds) {
        SortedSet<String> ids = new TreeSet<>(memberIds);
        if (totalMinor <= 0 || ids.isEmpty() || ids.size() != memberIds.size())
            throw new IllegalArgumentException("Need a positive amount and unique members");
        long base = totalMinor / ids.size(), extra = totalMinor % ids.size();
        SortedMap<String, Long> shares = new TreeMap<>();
        for (String id : ids) shares.put(id, base + (extra-- > 0 ? 1 : 0));
        return shares;
    }
}
