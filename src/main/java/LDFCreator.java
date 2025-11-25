import org.jetbrains.annotations.NotNull;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class LDFAmbulant {

    public static void CreateDrg_AT_Ambu_20xxCsv(final @NotNull String ldfFile, final @NotNull String treelistFile) {
        var ldfRecords = DatReader.readDatFile(ldfFile, DataTypeDefinition.LDFLIST_DEFINITION);
        var treelistRecords = DatReader.readDatFile(treelistFile, DataTypeDefinition.TREELIST_DEFINITION);

        var combined = BeideMappenInEine(ldfRecords, treelistRecords);
        try {
            ExportCombinedRecords(combined);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static ArrayList<HashMap<String, String>> BeideMappenInEine(List<HashMap<String, String>> ldfRecords, List<HashMap<String, String>> treelistRecords) {

        var result = new ArrayList<HashMap<String, String>>();
        for (var ldfRecord : ldfRecords) {
            var group = ldfRecord.get("Gruppe");
            var treeListRecord = treelistRecords.stream().filter(record -> record.get("Gruppe").equals(group)).findFirst().get();

            DecimalFormat df = new DecimalFormat("#.##");
            var combinedRecord = new HashMap<String, String>();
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

    private static void ExportCombinedRecords(List<HashMap<String, String>> combinedRecords) throws IOException {
        // TODO Auto-generated method stub
        var file = new File("combined_output.csv");
        var fileWriter = new BufferedWriter(new FileWriter(file, Charset.forName("Cp1252")));
        writeHeader(fileWriter);
        for (var record : combinedRecords) {
            fileWriter.write("EXTERNALSERVICE;" + record.get("Kurz") + record.get("Partition") + ";;");
            fileWriter.newLine();
            fileWriter.write("EXTERNALSERVICETEXT;" + record.get("Bezeichnung") + " / " + record.get("Partition") + ";de");
            fileWriter.newLine();
            fileWriter.write("PRICEDRG;1;" + record.get("DRGCW").replace(',', '.') + ";");
            fileWriter.write(record.get("DVWD").replace(',', '.') + ";");
            fileWriter.write(record.get("UGV").replace(',', '.') + ";;");
            fileWriter.write(record.get("OGV").replace(',', '.') + ";;;;;");
            fileWriter.write(";;;;");
            fileWriter.write(";");
            fileWriter.newLine();
        }
        fileWriter.close();
    }

    private static void writeHeader(BufferedWriter fileWriter) throws IOException {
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