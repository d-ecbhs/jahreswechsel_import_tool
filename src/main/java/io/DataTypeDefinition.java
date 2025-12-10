package io;

import jakarta.annotation.Nonnull;

import java.util.*;

public class DataTypeDefinition {

    private final List<FixedWidthColumn> columnDefinitions;

    public DataTypeDefinition(@Nonnull List<FixedWidthColumn> columnDefinitions) {
        validateColumnDefinitions(columnDefinitions);
        this.columnDefinitions = List.copyOf(columnDefinitions);
    }

    public static void validateColumnDefinitions(@Nonnull List<FixedWidthColumn> columnDefinitions) {
        if (columnDefinitions.isEmpty()) {
            throw new IllegalArgumentException("columnDefinitions must not be empty");
        }

        for (int i = 0; i < columnDefinitions.size(); i++) {
            FixedWidthColumn col = Objects.requireNonNull(columnDefinitions.get(i), "columnDefinitions contains null at index " + i);
            String name = col.name();
            if (col.start() < 1) {
                throw new IllegalArgumentException("start must be >= 1 for column " + name);
            }
            if (col.end() < col.start()) {
                throw new IllegalArgumentException("end must be >= start for column " + name);
            }
        }
    
        var overlap = checkIfColumnsDontOverlap(columnDefinitions);
        if (overlap.isPresent()) {
            var overlaps = overlap.get();
            throw new IllegalArgumentException("columns overlap: " + overlaps.first.name + " [" + overlaps.first.start + "," + overlaps.first.end + "] and " + overlaps.second.name + " [" + overlaps.second.start + "," + overlaps.second.end + "]");
        }
    }

    private static Optional<Overlap> checkIfColumnsDontOverlap(@Nonnull List<FixedWidthColumn> columnDefinitions) {
        List<Interval> intervals = new ArrayList<>();
        for (FixedWidthColumn c : columnDefinitions) {
            intervals.add(new Interval(c.start(), c.end(), c.name()));
        }
        intervals.sort(Comparator.comparingInt(i -> i.start));
        for (int i = 1; i < intervals.size(); i++) {
            Interval prev = intervals.get(i - 1);
            Interval cur = intervals.get(i);
            if (cur.start < prev.end) {
                return Optional.of(new Overlap(prev, cur));
            }
        }
        return Optional.empty();
    }

    private record Overlap(Interval first, Interval second) {}
    private record Interval(int start, int end, String name) { }

    public final @Nonnull List<FixedWidthColumn> getColumnDefinitions() {
        return columnDefinitions;
    }


   
}