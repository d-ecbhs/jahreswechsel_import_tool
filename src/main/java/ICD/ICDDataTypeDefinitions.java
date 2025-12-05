package ICD;

import io.DataTypeDefinition;
import io.FixedWidthColumn;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ICDDataTypeDefinitions {

    public static final @NotNull String CHAPTER_TABLE = "DIAGLIST - KAPITEL";
    public static final @NotNull String SUBCHAPTER_TABLE = "DIAGLIST - UNTERKAPITEL";
    public static final @NotNull String DIAGLIST_TABLE = "DIAGLIST";
    public static final @NotNull String DIAGLIST_3STELLER_TABLE = "DIAGLIST - 3STELLER";
    public static final @NotNull String DIAGLIST_ADD4STELLER_TABLE = "DIAGLIST - 4TE STELLE";


    public static DataTypeDefinition DIAGLIST_DEFINITION = new DataTypeDefinition(List.of(
            new FixedWidthColumn("Diagnose", 1, 6),
            new FixedWidthColumn("Kennzeichen", 8, 8),
            new FixedWidthColumn("Gruppe", 10, 17),
            new FixedWidthColumn("Hauptdiagnosengruppe", 19, 23),
            new FixedWidthColumn("Dummy", 25, 29),
            new FixedWidthColumn("Geschlecht", 31, 31),
            new FixedWidthColumn("Mindestalter", 33, 35),
            new FixedWidthColumn("Höchstalter", 37, 39),
            new FixedWidthColumn("Unwahrscheinlich", 41, 41),
            new FixedWidthColumn("HD ambulant (ohne ZD oder MEL)", 43, 43),
            new FixedWidthColumn("HD >0 Tage", 45, 45),
            new FixedWidthColumn("Bezeichnung", 47, 246),
            new FixedWidthColumn("Meldepflichtig", 248, 248),
            new FixedWidthColumn("Kurzbezeichnung", 250, 349),
            new FixedWidthColumn("Im stationären Aufenthalt erworben", 351, 351)));
}