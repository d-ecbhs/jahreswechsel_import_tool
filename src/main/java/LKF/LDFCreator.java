package LKF;

import io.DatReader;
import io.DataRow;
import io.DataTypeDefinition;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.Charset;
import java.text.DecimalFormat;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;


public class LDFCreator {

    private static final Charset ANSI = Charset.forName("Cp1252");
    private static final String OUTPUT_CSV_FILENAME = "DRG_AT_%d.csv";
    private static final String OUTPUT_CSV_FILENAME_AMB = "DRG_AT_Ambu_%d.csv";


    private static final List<String> AmbulantCodePrefix = List.of(
            "AMG",
            "APG"
    );
    private static final Predicate<? super DataRow> AmbulantFilter = record -> {
                String group = record.get("Gruppe");
                return AmbulantCodePrefix.stream().anyMatch(group::startsWith);
            };
    
    private static final Function<DataRow,Map<String,String>> MapAmbulantRecords = record -> Map.of("Kurz", record.get("Kurz"), "Bezeichnung", record.get("Bezeichnung"));
    

    public static void createDrgAT20XxCsv(final @NotNull String ldfFile, final @NotNull String treelistFile, final int year) throws IOException {
        var ldfRecords = DatReader.readDatFile(ldfFile, LKFDataTypeDefinitions.LDFLIST_DEFINITION);
        var treelistRecords = DatReader.readDatFile(treelistFile, LKFDataTypeDefinitions.TREELIST_DEFINITION);

        var combined = beideMappenInEine(ldfRecords, treelistRecords);
        var ambulantRecords = combined.stream().filter(AmbulantFilter).map(MapAmbulantRecords).distinct().toList();
        var stationalRecords = combined.stream().filter(Predicate.not(AmbulantFilter)).toList();
        try {
            exportStationäreLKF(String.format(OUTPUT_CSV_FILENAME, year), stationalRecords);
            exportAmbulanteLKF(String.format(OUTPUT_CSV_FILENAME_AMB, year), ambulantRecords);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static ArrayList<DataRow> beideMappenInEine(List<DataRow> ldfRecords, List<DataRow> treelistRecords) {

        var result = new ArrayList<DataRow>();
        for (var ldfRecord : ldfRecords) {
            var group = ldfRecord.get("Gruppe");
            var treeListRecord = treelistRecords.stream().filter(record -> record.get("Gruppe").equals(group)).findFirst().get();
            var df = DecimalFormat.getInstance(Locale.US);
           // DecimalFormat df = new DecimalFormat("#.##");
            df.setMinimumFractionDigits(0);
            var combinedRecord = new DataRow(List.of(
                    "Kurz", "Partition", "Bezeichnung", "DRGCW", "UGV", "OGV", "DVWD", "Gruppe"
            ));
            combinedRecord.put("Kurz", group);
            combinedRecord.put("Partition", ldfRecord.get("Knoten"));
            combinedRecord.put("Bezeichnung", treeListRecord.get("Bezeichnung"));
            combinedRecord.put("DRGCW", ldfRecord.get("LDF-Punkte"));
            combinedRecord.put("UGV", ldfRecord.get("BD-Untergrenze"));
            combinedRecord.put("OGV", ldfRecord.get("BD-Obergrenze"));
            combinedRecord.put("DVWD", df.format(Float.parseFloat(ldfRecord.get("BD-Mittelwert").replace(',', '.'))));
            combinedRecord.put("Gruppe", group.split("\\.")[0]);
            result.add(combinedRecord);
        }
        result.sort((java.util.Comparator.comparing(record -> record.get("Kurz"))));
        return result;
    }
    
    private static void exportAmbulanteLKF(final @NotNull String outputfilename, List<Map<String,String>> combinedRecords) throws IOException {
        try (var fileWriter = new BufferedWriter(new FileWriter(outputfilename, Charset.forName("Cp1252")))) {
            for (var record : combinedRecords) {
                fileWriter.write("EXTERNALSERVICE;" + record.get("Kurz") + ";;");
                fileWriter.newLine();
                fileWriter.write("EXTERNALSERVICETEXT;" + record.get("Bezeichnung") + ";de");
                fileWriter.newLine();
            }
        }
    }
    
    private static void exportStationäreLKF(final @NotNull String outputfilename, List<DataRow> combinedRecords) throws IOException {
        try (var fileWriter = new BufferedWriter(new FileWriter(outputfilename, ANSI))) {
            writeHeaderStationär(fileWriter);
            for (var record : combinedRecords) {
                fileWriter.write(getExternalserivce(record));
                fileWriter.newLine();
                fileWriter.write(getExternalserviceText(record));
                fileWriter.newLine();
                fileWriter.write(getPriceDrg(record));
                fileWriter.newLine();
            }
        }
    }

    private static String getExternalserivce(DataRow record) {
        return String.format("EXTERNALSERVICE;%s%s;;", 
                record.get("Kurz"), 
                record.get("Partition"));
    }

    private static String getExternalserviceText(DataRow record) {
        return String.format("EXTERNALSERVICETEXT;%s / %s;de", 
                record.get("Bezeichnung"), 
                record.get("Partition"));
    }
    
    private static String getPriceDrg(DataRow record) {
        return String.format("PRICEDRG;1;%s;%s;%s;;%s;;;;;;;;;;", 
                record.get("DRGCW").replace(',', '.'), 
                record.get("DVWD"), 
                record.get("UGV"), 
                record.get("OGV"));
    }
    
    private static void writeHeaderStationär(BufferedWriter fileWriter) throws IOException {
        fileWriter.write("MDC;LDF");
        fileWriter.newLine();
        fileWriter.write("MDCTEXT;LDF-Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";FEHLER;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Keine Zuordnung zu LDF-Pauschalen möglich;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";PFLEGE;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Pflege-Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";KJP;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Kinder- und Jugendpsychiatrie Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";VERBLEIB;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Überlieger Pauschale (am Jahresende verbleibende Patienten);de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";DIAG0PKT;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Ambulante Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";LANGZEIT;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Asylierungfall Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";NEURO;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Neurologische Pauschale inkl. Neurorehabilitation;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";GERIAT;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Medizinische Geriatrie Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";PALLIAT;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Palliativmedizinische Pauschale;de");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICE" + ";REMOB;;");
        fileWriter.newLine();
        fileWriter.write("EXTERNALSERVICETEXT" + ";Remobilisation/Nachsorge Pauschale;de");
        fileWriter.newLine();
    }
}