package io;

import org.jetbrains.annotations.NotNull;

import java.util.*;

public class DataTypeDefinition {

    private final List<FixedWidthColumn> columnDefinitions;
    //private HashMap<string, string> values;

    public DataTypeDefinition(@NotNull List<FixedWidthColumn> columnDefinitions) {
        validateColumnDefinitions(columnDefinitions);
        this.columnDefinitions = List.copyOf(columnDefinitions);
        // this.values = new HashMap<string, string>();
    }

    public static void validateColumnDefinitions(List<FixedWidthColumn> columnDefinitions) {
        Objects.requireNonNull(columnDefinitions, "columnDefinitions must not be null");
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

        // Prüfe Überlappungen: Intervalle [start, end]
        List<Interval> intervals = new ArrayList<>();
        for (FixedWidthColumn c : columnDefinitions) {
            intervals.add(new Interval(c.start(), c.end(), c.name()));
        }
        intervals.sort(Comparator.comparingInt(i -> i.start));
        for (int i = 1; i < intervals.size(); i++) {
            Interval prev = intervals.get(i - 1);
            Interval cur = intervals.get(i);
            if (cur.start < prev.end) {
                throw new IllegalArgumentException("columns overlap: " + prev.name + " [" + prev.start + "," + prev.end + "] and " + cur.name + " [" + cur.start + "," + cur.end + "]");
            }
        }
    }

    private static final class Interval {
        final int start;
        final int end;
        final String name;

        Interval(int start, int end, String name) {
            this.start = start;
            this.end = end;
            this.name = name;
        }
    }

    public final List<FixedWidthColumn> getColumnDefinitions() {
        return columnDefinitions;
    }


   
}