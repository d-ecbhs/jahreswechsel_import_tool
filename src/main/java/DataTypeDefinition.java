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


    public static DataTypeDefinition TREELIST_DEFINITION = new DataTypeDefinition(List.of(
            new FixedWidthColumn("Gruppe", 1, 8),
            new FixedWidthColumn("Bezeichnung", 10, 159),
            new FixedWidthColumn("Bereich", 161, 161)));

    public static DataTypeDefinition LDFLIST_DEFINITION = new DataTypeDefinition(List.of(
            new FixedWidthColumn("Gruppe", 1, 8),
            new FixedWidthColumn("Knoten", 10, 12),
            new FixedWidthColumn("LDF-Punkte", 14, 23),
            new FixedWidthColumn("Tageskomponente/Kontaktpunkte", 25, 34),
            new FixedWidthColumn("Leistungskomponente/Leistungspunkte", 36, 45),
            new FixedWidthColumn("Leistungskomponente/Leistungspunkte Filter-/Split-MEL", 47, 56),
            new FixedWidthColumn("Leistungskomponente/Leistungspunkte Nicht-Filter-MEL", 58, 67),
            new FixedWidthColumn("Leistungszuschlag", 69, 78),
            new FixedWidthColumn("BD-Untergrenze", 80, 84),
            new FixedWidthColumn("BD-Obergrenze", 86, 90),
            new FixedWidthColumn("BD-Mittelwert", 92, 103),
            new FixedWidthColumn("Splitkriterium 1", 105, 114),
            new FixedWidthColumn("Splitausprägung 1", 116, 125),
            new FixedWidthColumn("Splitbedingung 1", 127, 136),
            new FixedWidthColumn("Splitkriterium 2", 138, 147),
            new FixedWidthColumn("Splitausprägung 2", 149, 158),
            new FixedWidthColumn("Splitbedingung 2", 160, 169),
            new FixedWidthColumn("Splitkriterium 3", 171, 180),
            new FixedWidthColumn("Splitausprägung 3", 182, 191),
            new FixedWidthColumn("Splitbedingung 3", 193, 202),
            new FixedWidthColumn("Splitkriterium 4", 204, 213),
            new FixedWidthColumn("Splitausprägung 4", 215, 224),
            new FixedWidthColumn("Splitbedingung 4", 226, 235),
            new FixedWidthColumn("Splitkriterium 5", 237, 246),
            new FixedWidthColumn("Splitausprägung 5", 248, 257),
            new FixedWidthColumn("Splitbedingung 5", 259, 268),
            new FixedWidthColumn("Splitkriterium 6", 270, 279),
            new FixedWidthColumn("Splitausprägung 6", 281, 290),
            new FixedWidthColumn("Splitbedingung 6", 292, 301),
            new FixedWidthColumn("Splitkriterium 7", 303, 312),
            new FixedWidthColumn("Splitausprägung 7", 314, 323),
            new FixedWidthColumn("Splitbedingung 7", 325, 334)
    ));
}