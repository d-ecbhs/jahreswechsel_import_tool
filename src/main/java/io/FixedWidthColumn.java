package io;// java
/**
 * Repräsentiert eine fixe Spalte in einer Fixed‑Width Datei.
 *
 * Semantik:
 * - start ist 1‑basiert (erste Position = 1)
 * - end ist 1‑basiert und muss >= start sein
 * - für substring: use substring(zeroBasedStart(), zeroBasedEndExclusive())
 */
public record FixedWidthColumn(String name, int start, int end) {

    public FixedWidthColumn {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be null or blank");
        }
        if (start < 1) {
            throw new IllegalArgumentException("start must be >= 1: " + start);
        }
        if (end < start) {
            throw new IllegalArgumentException("end must be >= start: " + end + " < " + start);
        }
    }

    /** Anzahl Zeichen in dieser Spalte (inklusive). */
    public int length() {
        return end - start + 1;
    }

    /** Nullbasierten Startindex für substring (inklusive). */
    public int zeroBasedStart() {
        return start - 1;
    }

    /** Nullbasierten Endindex für substring (exklusiv) — passt zur aktuellen Nutzung von substring(..., end). */
    public int zeroBasedEndExclusive() {
        return end;
    }
}