package ICD;

import io.*;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.nio.charset.Charset;
import java.sql.SQLException;
import java.util.*;

public class AustriaICDImportFileGenerator {


    private static final String OUTPUT_CSV_FILENAME_MISSING_4LETTER = "missing_diagnoses.csv";
    private static final String DELIMITER = ";";
    private static final String PREFIX_LEVEL_3 = "LEVEL3";
    private static final String PREFIX_LEVEL_4 = "LEVEL4";
    private static final String PREFIX_DIAG = "DIAG";
    private static final char EN_DASH = '\u2013';
    private static final char MINUS = '-';
    private static final char CROSS = '†';
    private static final char PLUS = '+';
    private static final int MAXIMUM_DESCRIPTION_LENGTH = 253;

    public static void main(String[] args) throws ParseException {
        var commandLine = parseCommandLine(args);
        var inputFilePath = commandLine.getOptionValue("i");
        var outputFilePath = commandLine.getOptionValue("o");
        var additionalDiagnosesFilePath = commandLine.getOptionValue("a");
        var missingPath = commandLine.getOptionValue("m");
        if (missingPath == null) {
            missingPath = OUTPUT_CSV_FILENAME_MISSING_4LETTER;
        }

        var additionalDescriptions = readAdditionalDescriptionFile(additionalDiagnosesFilePath);

        try (var accessReader = new AccessReader(inputFilePath)) {
            var allDiagnoses = accessReader.readTable(ICDDataTypeDefinitions.DIAGLIST_TABLE);
            allDiagnoses.addColumn("Leaf", "Y");
            
            // missing parent allDiagnoses are only to be expected for allDiagnoses with more than 3 digits. 
            // the import file contains the complete set of 3 digit allDiagnoses.
            var missingParentDiagnoses = checkForMissingDiagnoses(allDiagnoses, additionalDescriptions);
            if (!areDiagnosesComplete(missingParentDiagnoses, additionalDescriptions)) {
                writeCsv(missingPath, missingParentDiagnoses);
                System.out.println(
                        " Missing4 letter codes found and exported to " + OUTPUT_CSV_FILENAME_MISSING_4LETTER);
                return;
            }

            var dataToWrite = new ArrayList<String>();
            var chapters = accessReader.readTable(ICDDataTypeDefinitions.CHAPTER_TABLE);
            dataToWrite.addAll(createChapters(chapters));

            var subChapters = accessReader.readTable(ICDDataTypeDefinitions.SUBCHAPTER_TABLE);
            dataToWrite.addAll(createSubChapters(subChapters));

            var diagnoses3Digits = accessReader.readTable(ICDDataTypeDefinitions.DIAGLIST_3STELLER_TABLE);
            dataToWrite.addAll(createLevel3Entries(diagnoses3Digits, allDiagnoses));
            dataToWrite.addAll(createLevel4Entries(allDiagnoses, additionalDescriptions));

            dataToWrite.addAll(create3DigitDiagnosesEntries(diagnoses3Digits, allDiagnoses));
            dataToWrite.addAll(createOtherDiagnosesEntries(allDiagnoses, additionalDescriptions));
            
            writeCsv(outputFilePath, dataToWrite);
        } catch (SQLException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean areDiagnosesComplete(Collection<String> missingCodes, HashMap<String, String> additionalDescriptions) {
        return missingCodes.isEmpty() || missingCodes.stream()
                .allMatch(additionalDescriptions::containsKey);
    }

    private static CommandLine parseCommandLine(String[] args) throws ParseException {
        var options = createOptions();
        return new DefaultParser().parse(options, args);
    }

    private static Options createOptions() {
        return new Options().addRequiredOption("i", "input", true, "Official austrian Stammdaten catalog (.mdb)")
                .addRequiredOption("o", "output", true, "Set file (.csv)")
                .addOption("a", "additional", true, "Additional file containing missing diagnoses (.csv)")
                .addOption("m","missing", true, "(Output) Target to store found missing diagnoses (.csv)");
    }

    private static HashMap<String, String> readAdditionalDescriptionFile(String filepath) {
        var result = new HashMap<String, String>();
        if (filepath == null) {
            return result;
        }

        try (var fileReader = new BufferedReader(new FileReader(filepath, Utils.ANSI))) {
            while (fileReader.ready()) {
                var line = fileReader.readLine();
                if (StringUtils.isBlank(line)) {
                    break;
                }
                var split_line = line.split(DELIMITER);
                if (split_line.length != 2) {
                    throw new RuntimeException("Invalid line in additional description file: " + filepath);
                }
                var diagnosis = split_line[0];
                var description = split_line[1];
                result.put(diagnosis, description);
            }
        } catch (IOException e) {
            System.out.println("NO additional codes found!");
        }
        return result;
    }

   
    private static Collection<String> createChapters(Table chapters) {
        var exportRows = new ArrayList<String>();
        final String CHAPTER = "CHAPTER";
        for (var row : chapters.rows()) {
            String chapterNr = row.get("Kapitel").trim();
            String desc = sanitizeDescription(row.get("Beschreibung"));
            String exportRow = String.join(DELIMITER, CHAPTER, chapterNr, desc);
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    private static Collection<String> createSubChapters(Table subChapters) {
        var exportRows = new ArrayList<String>();
        final String GROUP = "GROUP";
        for (var row : subChapters.rows()) {
            String chapterNr = row.get("Unterkapitel").trim();
            String desc = sanitizeDescription(row.get("Beschreibung"));
            String exportRow = String.join(DELIMITER, GROUP, chapterNr.substring(0, 2), chapterNr, desc);
            exportRows.add(exportRow);
        }
        return exportRows;
    }


    private static Collection<String> createLevel3Entries(Table diag3Steller, Table diagnoses) {
        var exportRows = new ArrayList<String>();
        for (var row : diag3Steller.rows()) {
            String diagNr = row.get("Diagnose");
            String unterkapitel = diagnoses.rows().stream().filter(r -> r.get("Diagnose").startsWith(diagNr))
                    .map(r -> r.get("Unterkapitel")).findFirst().orElseThrow();
            String exportRow = String.join(";", PREFIX_LEVEL_3, unterkapitel, diagNr,
                    sanitizeDescription(row.get("Bezeichnung")));
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    
    private static Collection<String> checkForMissingDiagnoses(Table diaglist, HashMap<String, String> providedDiags) {
        var parentCodeMap = new HashMap<>(providedDiags);
        for (var row : diaglist.rows().stream().sorted(Comparator.reverseOrder()).toList()) {
            var diagNr = row.get("Diagnose");
            var stelligkeit = getArity(diagNr);
            if (stelligkeit == 5) {
                var approximateCode = 5;
                while (!parentCodeMap.containsKey(diagNr.substring(0, approximateCode)) && approximateCode > 3) {
                    //  parentCodeMap.put(diagNr.substring(0, approximateCode), StringUtils.EMPTY);
                    approximateCode--;
                }
                if (parentCodeMap.containsKey(diagNr.substring(0, approximateCode))) {
                    parentCodeMap.put(diagNr.substring(0, 5), parentCodeMap.get(diagNr.substring(0, approximateCode)));
                }
                if (!parentCodeMap.containsKey(diagNr.substring(0, 5))) {
                    parentCodeMap.put(diagNr.substring(0, 5), StringUtils.EMPTY);

                }
            } else {
                parentCodeMap.put(diagNr, diagNr);
            }

        }
        return parentCodeMap.entrySet().stream().filter(entry -> StringUtils.isBlank(entry.getValue()))
                .map(Map.Entry::getKey).toList();
    }

    private static Collection<String> createLevel4Entries(final @NotNull Table diagnoses, final @NotNull HashMap<String, String> additionalCodes) {
        var exportRows = new ArrayList<String>();
        var relevantDiags = new TreeMap<String, String>(Collections.reverseOrder());
        
        //insert missing diagnoses
        relevantDiags.putAll(additionalCodes);
        
        //find diagnoses with 4 digits (ignoring '.') which are parents to other 5 digit diagnoses
        var diags5digitNumber = diagnoses.rows().stream().filter(r -> r.get("Diagnose").length() == 6)
                .map(r -> r.get("Diagnose").substring(0, 5)).toList();
        diagnoses.rows().stream().filter(r -> diags5digitNumber.contains(r.get("Diagnose")))
                .forEach(r -> relevantDiags.put(r.get("Diagnose"), r.get("Bezeichnung")));
       
        for (var entry : relevantDiags.entrySet()) {
            var code = entry.getKey();
            var description = sanitizeDescription(entry.getValue());
            var len = code.length();
            exportRows.add(String.format("%s;%s;%s;%s", PREFIX_LEVEL_4, code.substring(0, 3),
                    code.substring(0, Math.min(len, 5)), description));
        }

        return exportRows;
    }

    private static Collection<String> create3DigitDiagnosesEntries(final @NotNull Table diag3Steller, final @NotNull Table diagnoses) {
        var exportRows = new ArrayList<String>();
        String steller = "3";
        for (var row : diag3Steller.rows()) {
            String diagNr = row.get("Diagnose");
            // some 3 digit diagnoses double as leaf and node, to check this we see if the diagnoses contain the exact diag. 
            // if not we use the best match we can find to fill the provided data.
            var exactMatch = diagnoses.rows().stream().filter(r -> r.get("Diagnose").equals(diagNr)).findFirst();
            var diag = diagnoses.rows().stream().filter(r -> r.get("Diagnose").startsWith(diagNr)).findFirst()
                    .orElseThrow();

            var isLeaf = exactMatch.isPresent();
            var leaf = isLeaf ? "Y" : "N";
    
            String parent = diag.get("Unterkapitel");
            String codeSgbv = isLeaf ? diagNr : diagNr + ".-";
            String gender = isLeaf ? diag.get("Geschlecht") : "";
            String bezeichnung = sanitizeDescription(row.get("Bezeichnung"));
            String stationärErworben = diag.get("Stationär_erworben").equalsIgnoreCase("j") ? "1" : "";
            String rare = isLeaf ? diag.get("Unwahrscheinlich") : "";
            var artAmtl = isLeaf ? getArtAmtl(diag) : "V";
            String exportRow = String.join(";", PREFIX_DIAG, steller, parent, diagNr, codeSgbv, rare, gender, leaf,
                    artAmtl, bezeichnung, stationärErworben);
            exportRows.add(exportRow);
        }
        return exportRows;
    }
   

    private static Collection<String> createOtherDiagnosesEntries(final @NotNull Table diagnoses,
            final @NotNull HashMap<String, String> additionalCodes) {
        var exportRows = new ArrayList<String>();
        createEntriesForMissingDiagnoses(additionalCodes, exportRows);
        
        for (var diag : diagnoses.rows().stream().filter(row -> getArity(row.get(0)) > 3).toList()) {
            String diagNr = diag.get("Diagnose");
            var arity = String.format("%d", getArity(diagNr));
            String parent = findParent(diagNr, additionalCodes);
            String rare = diag.get("Unwahrscheinlich");
            String gender = diag.get("Geschlecht");
            String codeSgbv = diagNr;
            String leaf = diag.get("Leaf");
            String bezeichnung = sanitizeDescription(diag.get("Bezeichnung"));
            String stationärErworben = diag.get("Stationär_erworben").equalsIgnoreCase("j") ? "1" : "";
            String artAmtl = getArtAmtl(diag);
            String exportRow = String.join(";", PREFIX_DIAG, arity, parent, diagNr, codeSgbv, rare, gender, leaf,
                    artAmtl, bezeichnung, stationärErworben);
            exportRows.add(exportRow);
        }

        return exportRows;
    }

    private static void createEntriesForMissingDiagnoses(@NotNull HashMap<String, String> additionalCodes, @NotNull ArrayList<String> exportRows) {
        for (var additional : additionalCodes.entrySet()) {
            var diagNr = additional.getKey();
            var description = sanitizeDescription(additional.getValue());
            if (getArity(diagNr) < 3) {
                continue;
            }
            exportRows.add(
                    String.join(";", PREFIX_DIAG, String.format("%d", getArity(diagNr)), removeDigit(diagNr), diagNr,
                            diagNr, "", "", "N", "V", description, ""));
        }
    }

    private static String sanitizeDescription(@NotNull String description) {
        description = description.replace(CROSS, PLUS);
        description = description.replace(EN_DASH, MINUS);
        return StringUtils.truncate(description.replace(";", ":").trim(), MAXIMUM_DESCRIPTION_LENGTH);
    }

    private static String removeDigit(final @NotNull String diagNr) {
        var shorterDiag = diagNr.substring(0, diagNr.length() - 1);
        if (shorterDiag.endsWith(".")) {
            return removeDigit(shorterDiag);
        }
        return shorterDiag;
    }

    private static String findParent(final @NotNull String diagNr,
            final @NotNull HashMap<String, String> additionalCodes) {
        if (additionalCodes.containsKey(diagNr.substring(0, 3))) {
            return diagNr.substring(0, 3);
        }
        return getArity(diagNr) == 5 ? diagNr.substring(0, 5) : diagNr.substring(0, 3);
    }

    private static int getArity(final @NotNull String diagnosis) {
        return diagnosis.length() < 3 ? diagnosis.length() : diagnosis.length() - 1;
    }

    private static String getArtAmtl(final @NotNull DataRow diagrow) {
        return (diagrow.get(0).startsWith("9") || diagrow.get(1).equals("*")) ? "O"
                : (diagrow.get(1).equals("!") ? "Z" : "P");
    }

    private static void writeCsv(final @NotNull String filename, final @NotNull Collection<String> data) throws IOException {
        var file = new File(filename);
        try (var fileWriter = new BufferedWriter(new FileWriter(file, Charset.forName("Cp1252")))) {
            for (var line : data) {
                fileWriter.write(line);
                fileWriter.newLine();
            }
        }
    }
}