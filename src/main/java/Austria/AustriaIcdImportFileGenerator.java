package Austria;

import io.*;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.lang3.StringUtils;
import jakarta.annotation.Nonnull;
import org.hsqldb.lib.StringUtil;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Year;
import java.util.*;

public class AustriaIcdImportFileGenerator {

    private static final @Nonnull String OUTPUT_CSV_FILENAME_MISSING_4LETTER = "missing_diagnoses.csv";
    private static final @Nonnull String OUTPUT_CSV_ICD = "ICD_AT_%d.csv";
    private static final @Nonnull String OUTPUT_CSV_ICD_UEBER = "ICD_UEBER_AT_%d.csv";
    private static final @Nonnull String OUTPUT_CSV_ICD_SCHLAGWORT = "ICD_SCHLAG_AT_%d.csv";
    private static final @Nonnull String OUTPUT_CSV_ICD_KREUZSTERN = "ICD_STERNKREUZ_AT_%d.csv";
    private static final @Nonnull String OUTPUT_CSV_ICD_ICPM = "ICPM_AT_%d.csv";
    
    //Table constants
    private static final @Nonnull String CHAPTER_TABLE = "DIAGLIST - KAPITEL";
    private static final @Nonnull String SUBCHAPTER_TABLE = "DIAGLIST - UNTERKAPITEL";
    private static final @Nonnull String DIAGLIST_TABLE = "DIAGLIST";
    private static final @Nonnull String DIAGLIST_3STELLER_TABLE = "DIAGLIST - 3STELLER";
    private static final @Nonnull String SCHLAGWORT_TABLE = "ICD10_TH";
    private static final @Nonnull String STERNKREUZ_TABLE = "STERNKR";
    private static final @Nonnull String MELLIST_TABLE = "MELLIST";
    private static final @Nonnull String MELLIST_CHAPTERS_TABLE = "MELLIST - KAPITEL";
    private static final @Nonnull String MELLIST_SUBCHAPTERS_TABLE = "MELLIST - UNTERKAPITEL";
    
    //Column constants
    private static final @Nonnull String COLUMN_DIAGNOSE = "Diagnose";
    private static final @Nonnull String COLUMN_DESCRIPTION = "Beschreibung";
    private static final @Nonnull String COLUMN_DESCRIPTION_ALT = "Bezeichnung";
    private static final @Nonnull String COLUMN_CHAPTER = "Kapitel";
    private static final @Nonnull String COLUMN_SUBCHAPTER = "Unterkapitel";
    private static final @Nonnull String COLUMN_GENDER = "Geschlecht";
    private static final @Nonnull String COLUMN_RARE = "Unwahrscheinlich";
    private static final @Nonnull String COLUMN_STATIONARY = "Stationär_erworben";
    private static final @Nonnull String COLUMN_STERN_CODE_MIN = "SternCodeMin";
    private static final @Nonnull String COLUMN_STERN_CODE_MAX = "SternCodeMax";
    private static final @Nonnull String COLUMN_KREUZ_CODE_MIN = "KreuzCodeMin";
    private static final @Nonnull String COLUMN_KREUZ_CODE_MAX = "KreuzCodeMax";
    private static final @Nonnull String COLUMN_SERVICE = "Leistung";
    private static final @Nonnull String COLUMN_SHORTTEXT = "Kurztext";
    private static final @Nonnull String COLUMN_LONGTEXT = "Langtext";
    private static final @Nonnull String COLUMN_SOURCE = "Quelle";
    private static final @Nonnull String COLUMN_DOC_OUTPATIENT = "ErfassungAmbulant";
    private static final @Nonnull String COLUMN_DOC_INPATIENT = "ErfassungStationär";
    private static final @Nonnull String COLUMN_DIAGNOSE_INPATIENT = "DiagnoseAmbulant";
    
    // misc
    private static final @Nonnull String LOCALIZATION_LE_JE_SEITE = "LE=je Seite";

    //Ouput formatting constants
    private static final @Nonnull String DELIMITER = ";";
    private static final @Nonnull String PREFIX_LEVEL_3 = "LEVEL3";
    private static final @Nonnull String PREFIX_LEVEL_4 = "LEVEL4";
    private static final @Nonnull String PREFIX_DIAG = "DIAG";
    private static final @Nonnull String DIAGNOSIS_CODE_SHORTEN_SUFFIX = ".-";
    private static final @Nonnull String SCHLAGWORT_FORMAT = "DIAGSCHLAG;1;%s;%s";
    private static final @Nonnull String STERNKREUZ_FORMAT = "STERNKREUZ;6;%s;%s;%s;%s";
    private static final @Nonnull String ICPM_FORMAT_CHAPTER = "CHAPTER;%s;%s";
    private static final @Nonnull String ICPM_FORMAT_GROUP = "GROUP;%s;%s.%s;%s";
    private static final @Nonnull String ICPM_FORMAT_MELKAL = "MELKAL;%s;%s;%s;%s;%s.%s;%s;%s;%s;%s;%s";

    public static void main(String[] args) throws ParseException {
        var commandLine = parseCommandLine(args);
        var inputFilePath = commandLine.getOptionValue("i");
        var outputTargetDirectory = commandLine.getOptionValue("o");
        var additionalDiagnosesFilePath = commandLine.getOptionValue("a");
        var year = StringUtil.isEmpty(commandLine.getOptionValue("y")) ? Year.now().getValue() : Integer.parseInt(commandLine.getOptionValue("y"));
        
        var missingPath = Path.of(outputTargetDirectory, OUTPUT_CSV_FILENAME_MISSING_4LETTER);
        var additionalDescriptions = readAdditionalDescriptionFile(additionalDiagnosesFilePath);
        var icdAtOutput = Path.of(outputTargetDirectory, String.format(OUTPUT_CSV_ICD, year));
        var icdAtSchlagwortOutput = Path.of(outputTargetDirectory, String.format(OUTPUT_CSV_ICD_SCHLAGWORT, year));
        var icdAtKreuzSternOutput = Path.of(outputTargetDirectory, String.format(OUTPUT_CSV_ICD_KREUZSTERN, year));
        var icdAtIcpmOutput = Path.of(outputTargetDirectory, String.format(OUTPUT_CSV_ICD_ICPM, year));
        
        try (var accessReader = new AccessReader(inputFilePath)) {
            var allDiagnoses = accessReader.readTable(DIAGLIST_TABLE);
            var chapters = accessReader.readTable(CHAPTER_TABLE);
            var subChapters = accessReader.readTable(SUBCHAPTER_TABLE);
            var diagnoses3Digits = accessReader.readTable(DIAGLIST_3STELLER_TABLE);
            var schlagwörter = accessReader.readTable(SCHLAGWORT_TABLE);
            var kreuzstern = accessReader.readTable(STERNKREUZ_TABLE); 
            var melList = accessReader.readTable(MELLIST_TABLE);
            var melListChapters = accessReader.readTable(MELLIST_CHAPTERS_TABLE);
            var melListSubChapters = accessReader.readTable(MELLIST_SUBCHAPTERS_TABLE);
            
            // missing parent allDiagnoses are only to be expected for allDiagnoses with more than 3 digits. 
            // the import file contains the complete set of 3 digit allDiagnoses.
            var missingParentDiagnoses = checkForMissingDiagnoses(allDiagnoses, additionalDescriptions);
            if (!areDiagnosesComplete(missingParentDiagnoses, additionalDescriptions)) {
                writeCsv(missingPath, missingParentDiagnoses);
                System.out.println(
                        " Missing4 letter codes found and exported to " + OUTPUT_CSV_FILENAME_MISSING_4LETTER);
                return;
            }
            writeImportSetForDiagnoses(chapters, subChapters, diagnoses3Digits, allDiagnoses, additionalDescriptions, icdAtOutput);
            writeSchlagwortImportFile(schlagwörter, icdAtSchlagwortOutput);
            writeSternKreuzImportFile(kreuzstern, icdAtKreuzSternOutput);
            writeIcpmImportFile(melList, melListChapters, melListSubChapters, icdAtIcpmOutput);
        } catch (SQLException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void writeImportSetForDiagnoses(Table chapters, Table subChapters, Table diagnoses3Digits, Table allDiagnoses,
            HashMap<String, String> additionalDescriptions, @Nonnull Path outputFilePath) throws IOException {
        var dataToWrite = new ArrayList<String>();
        dataToWrite.addAll(createChapters(chapters));
        dataToWrite.addAll(createSubChapters(subChapters));
        dataToWrite.addAll(createLevel3Entries(diagnoses3Digits, allDiagnoses));
        dataToWrite.addAll(createLevel4Entries(allDiagnoses, additionalDescriptions));
        dataToWrite.addAll(create3DigitDiagnosesEntries(diagnoses3Digits, allDiagnoses));
        dataToWrite.addAll(createOtherDiagnosesEntries(allDiagnoses, additionalDescriptions));
        writeCsv(outputFilePath, dataToWrite);
    }

    private static boolean areDiagnosesComplete(Collection<String> missingCodes,
            HashMap<String, String> additionalDescriptions) {
        return missingCodes.isEmpty() || missingCodes.stream()
                .allMatch(additionalDescriptions::containsKey);
    }

    private static CommandLine parseCommandLine(String[] args) throws ParseException {
        var options = createOptions();
        return new DefaultParser().parse(options, args);
    }

    private static Options createOptions() {
        return new Options().addRequiredOption("i", "input", true, "Official austrian Stammdaten catalog (.mdb)")
                .addRequiredOption("o", "output", true, "Ouputfolder for generated csv files")
                .addOption("a", "additional", true, "Additional file containing missing diagnoses (.csv)")
                .addOption("y", "year", true, "The year of the generated files (YYYY)");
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
            String desc = Utils.sanitizeDescription(row.get(COLUMN_DESCRIPTION));
            String exportRow = String.join(DELIMITER, CHAPTER, chapterNr, desc);
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    private static Collection<String> createSubChapters(Table subChapters) {
        var exportRows = new ArrayList<String>();
        final String GROUP = "GROUP";
        for (var row : subChapters.rows()) {
            String chapterNr = row.get(COLUMN_SUBCHAPTER).trim();
            String desc = Utils.sanitizeDescription(row.get(COLUMN_DESCRIPTION));
            String exportRow = String.join(DELIMITER, GROUP, chapterNr.substring(0, 2), chapterNr, desc);
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    private static Collection<String> createLevel3Entries(Table diag3Steller, Table diagnoses) {
        var exportRows = new ArrayList<String>();
        for (var row : diag3Steller.rows()) {
            String diagNr = row.get(COLUMN_DIAGNOSE);
            String unterkapitel = diagnoses.rows().stream().filter(r -> r.get(COLUMN_DIAGNOSE).startsWith(diagNr))
                    .map(r -> r.get(COLUMN_SUBCHAPTER)).findFirst().orElseThrow();
            String exportRow = String.join(";", PREFIX_LEVEL_3, unterkapitel, diagNr,
                    Utils.sanitizeDescription(row.get(COLUMN_DESCRIPTION_ALT)));
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    private static Collection<String> checkForMissingDiagnoses(Table diaglist, HashMap<String, String> providedDiags) {
        var parentCodeMap = new HashMap<>(providedDiags);
        for (var row : diaglist.rows().stream().sorted(Comparator.reverseOrder()).toList()) {
            var diagNr = row.get(COLUMN_DIAGNOSE);
            var stelligkeit = getArity(diagNr);
            if (stelligkeit == 5) {
                var approximateCode = 5;
                while (!parentCodeMap.containsKey(diagNr.substring(0, approximateCode)) && approximateCode > 3) {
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

    private static Collection<String> createLevel4Entries(final @Nonnull Table diagnoses,
            final @Nonnull HashMap<String, String> additionalCodes) {
        var exportRows = new ArrayList<String>();
        var relevantDiags = new TreeMap<String, String>(Collections.reverseOrder());

        //insert missing diagnoses
        relevantDiags.putAll(additionalCodes);

        //find diagnoses with 4 digits (ignoring '.') which are parents to other 5 digit diagnoses
        var diags5digitNumber = diagnoses.rows().stream().filter(r -> r.get(COLUMN_DIAGNOSE).length() == 6)
                .map(r -> r.get(COLUMN_DIAGNOSE).substring(0, 5)).toList();
        diagnoses.rows().stream().filter(r -> diags5digitNumber.contains(r.get(COLUMN_DIAGNOSE)))
                .forEach(r -> relevantDiags.put(r.get(COLUMN_DIAGNOSE), r.get(COLUMN_DESCRIPTION_ALT)));

        for (var entry : relevantDiags.entrySet()) {
            var code = entry.getKey();
            var description = Utils.sanitizeDescription(entry.getValue());
            var len = code.length();
            exportRows.add(String.format("%s;%s;%s;%s", PREFIX_LEVEL_4, code.substring(0, 3),
                    code.substring(0, Math.min(len, 5)), description));
        }

        return exportRows;
    }

    private static Collection<String> create3DigitDiagnosesEntries(final @Nonnull Table diag3Steller,
            final @Nonnull Table diagnoses) {
        var exportRows = new ArrayList<String>();
        for (var row : diag3Steller.rows()) {
            String diagNr = row.get(COLUMN_DIAGNOSE);
            // some 3 digit diagnoses double as leaf and node, to check this we see if the diagnoses contain the exact diag. 
            // if not we use the best match we can find to fill the provided data.
            var exactMatch = diagnoses.rows().stream().filter(r -> r.get(COLUMN_DIAGNOSE).equals(diagNr)).findFirst();
            var isLeaf = exactMatch.isPresent();

            //copy diagnosis because it will be used again in the export of the >4 digit diagnoses
            var diagnose = new DataRow(isLeaf ? exactMatch.get()
                    : diagnoses.rows().stream().filter(r -> r.get(COLUMN_DIAGNOSE).startsWith(diagNr)).findFirst()
                            .orElseThrow());
            diagnose.put(COLUMN_DIAGNOSE, row.get(COLUMN_DIAGNOSE));
            diagnose.put(COLUMN_DESCRIPTION_ALT, row.get(COLUMN_DESCRIPTION_ALT));
            exportRows.add(createDiagExportString(diagnose, isLeaf));
        }
        return exportRows;
    }

    private static Collection<String> createOtherDiagnosesEntries(final @Nonnull Table diagnoses,
            final @Nonnull HashMap<String, String> additionalCodes) {
        var exportRows = new ArrayList<String>();
        createEntriesForMissingDiagnoses(additionalCodes, exportRows);

        for (var diagnose : diagnoses.rows().stream().filter(row -> getArity(row.get(0)) > 3).toList()) {
            exportRows.add(createDiagExportString(diagnose, true, additionalCodes));
        }
        
        exportRows.sort(String::compareTo);

        return exportRows;
    }

    private static @Nonnull String createDiagExportString(@Nonnull DataRow diagnose, boolean isLeaf) {
        return createDiagExportString(diagnose, isLeaf, new HashMap<>());
    }

    private static @Nonnull String createDiagExportString(@Nonnull DataRow diagnose, boolean isLeaf,
            @Nonnull HashMap<String, String> additionalCodes) {
        var diagnumber = diagnose.get(COLUMN_DIAGNOSE);
        var arity = String.format("%d", getArity(diagnumber));
        var leaf = isLeaf ? "Y" : "N";
        String parent = (isLeaf && getArity(diagnumber) > 3) ? findParent(diagnumber, additionalCodes)
                : diagnose.get(COLUMN_SUBCHAPTER);
        String codeSgbv = isLeaf ? diagnumber : diagnumber + DIAGNOSIS_CODE_SHORTEN_SUFFIX;
        String gender = isLeaf ? diagnose.get(COLUMN_GENDER) : "";
        String description = Utils.sanitizeDescription(diagnose.get(COLUMN_DESCRIPTION_ALT));
        String stationary = diagnose.get(COLUMN_STATIONARY).equalsIgnoreCase("j") ? "1" : "";
        String rare = isLeaf ? diagnose.get(COLUMN_RARE) : "";
        var artAmtl = isLeaf ? getArtAmtl(diagnose) : "V";
        return String.join(DELIMITER, PREFIX_DIAG, arity, parent, diagnumber, codeSgbv, rare, gender, leaf,
                artAmtl, description, stationary);
    }

    private static void createEntriesForMissingDiagnoses(@Nonnull HashMap<String, String> additionalCodes,
            @Nonnull ArrayList<String> exportRows) {
        for (var additional : additionalCodes.entrySet()) {
            var diagNr = additional.getKey();
            var description = Utils.sanitizeDescription(additional.getValue());
            if (getArity(diagNr) < 3) {
                continue;
            }
            exportRows.add(
                    String.join(";", PREFIX_DIAG, String.format("%d", getArity(diagNr)),
                            Utils.shortenDiagnosisNumber(diagNr), diagNr,
                            diagNr, "", "", "N", "V", description, ""));
        }
    }

    private static void writeSchlagwortImportFile(@Nonnull Table schlagwortTable, @Nonnull Path outputFile) throws IOException {
        var schlagwörter = new ArrayList<String>();
        for(var row : schlagwortTable.rows()) {
            var diagnose = row.get(COLUMN_DIAGNOSE);
            var description = row.get(COLUMN_DESCRIPTION_ALT);
            schlagwörter.add(String.format(SCHLAGWORT_FORMAT, StringUtils.trim(diagnose), Utils.sanitizeDescription(description)));
        }   
        writeCsv(outputFile, schlagwörter);
    }
    
    private static void writeSternKreuzImportFile(@Nonnull Table kreuzSternTable, @Nonnull Path outputFile) throws IOException {
        var sternKreuz = new ArrayList<String>();
        for (var row : kreuzSternTable.rows()) {
            var sternCodeMin = row.get(COLUMN_STERN_CODE_MIN);
            var sternCodeMax= row.get(COLUMN_STERN_CODE_MAX);
            var kreuzCodeMin = row.get(COLUMN_KREUZ_CODE_MIN);
            var kreuzCodeMax = row.get(COLUMN_KREUZ_CODE_MAX);
            sternKreuz.add(String.format(STERNKREUZ_FORMAT,sternCodeMin, sternCodeMax, kreuzCodeMin, kreuzCodeMax));
        }
        writeCsv(outputFile, sternKreuz);
    }
    
    private static void writeIcpmImportFile(@Nonnull Table melList, @Nonnull Table melListChapters, @Nonnull Table melListSubChapters, @Nonnull Path outputFile) throws IOException {
        var icpms = new ArrayList<String>();
        for(var row : melListChapters.rows().stream().sorted((c1, c2) -> c1.get(COLUMN_CHAPTER).compareTo(c2.get(COLUMN_CHAPTER))).toList()) {
            var chapter = row.get(COLUMN_CHAPTER).trim();
            var description = Utils.sanitizeDescription(row.get(COLUMN_DESCRIPTION));
            icpms.add(String.format(ICPM_FORMAT_CHAPTER, chapter, description));
        }

        for(var row : melListSubChapters.rows().stream().sorted((c1, c2) -> c1.get(COLUMN_SUBCHAPTER).compareTo(c2.get(COLUMN_SUBCHAPTER))).toList()) {
            var subchapter = row.get(COLUMN_SUBCHAPTER).trim();
            var i = subchapter.indexOf(".");
            var group = StringUtils.left(subchapter, i).trim();
            var icpm = Utils.removeTrailingZeros(StringUtils.substring(subchapter, i+1).trim());
            var description = Utils.sanitizeDescription(row.get(COLUMN_DESCRIPTION));
            icpms.add(String.format(ICPM_FORMAT_GROUP, group, Utils.removeTrailingZeros(group), icpm, description));
        }
        for(var row : melList.rows().stream().sorted((r1, r2) -> r1.get(COLUMN_SERVICE).compareTo(r2.get(COLUMN_SERVICE))).toList()) {
            var service = row.get(COLUMN_SERVICE).trim();
            var shorttext = Utils.sanitizeDescription(row.get(COLUMN_SHORTTEXT));
            var longtext = Utils.sanitizeDescription(row.get(COLUMN_LONGTEXT));
            var chapter = Utils.removeTrailingZeros(row.get(COLUMN_CHAPTER).trim());
            var subchapter = Utils.removeTrailingZeros(row.get(COLUMN_SUBCHAPTER).trim());
            var i = subchapter.indexOf(".");
            var group = StringUtils.left(subchapter, i).trim();
            var icpm = Utils.removeTrailingZeros(StringUtils.substring(subchapter, i+1).trim());
            var localization = longtext.contains(LOCALIZATION_LE_JE_SEITE) ? "J" : "N";
            var source = row.get(COLUMN_SOURCE).trim().toUpperCase();
            var documentationOutpatient = row.get(COLUMN_DOC_OUTPATIENT).equalsIgnoreCase("J") ? "Y" : "N";
            var documentationInpatient = row.get(COLUMN_DOC_INPATIENT).equalsIgnoreCase("J") ? "Y" : "N";
            var diagnosisOutpatient = row.get(COLUMN_DIAGNOSE_INPATIENT).equalsIgnoreCase("J") ? "Y" : "N";
            icpms.add(String.format(ICPM_FORMAT_MELKAL, service, shorttext, longtext, chapter, group, icpm, localization, source, documentationOutpatient, documentationInpatient,diagnosisOutpatient));   
        }
        writeCsv(outputFile, icpms);
    }

    private static String findParent(final @Nonnull String diagNr,
            final @Nonnull HashMap<String, String> additionalCodes) {
        if (additionalCodes.containsKey(diagNr.substring(0, 3))) {
            return diagNr.substring(0, 3);
        }
        return getArity(diagNr) == 5 ? diagNr.substring(0, 5) : diagNr.substring(0, 3);
    }

    private static int getArity(final @Nonnull String diagnosis) {
        return diagnosis.length() <= 3 ? diagnosis.length() : diagnosis.length() - 1;
    }

    private static String getArtAmtl(final @Nonnull DataRow diagrow) {
        return (diagrow.get(0).startsWith("9") || diagrow.get(1).equals("*")) ? "O"
                : (diagrow.get(1).equals("!") ? "Z" : "P");
    }

    private static void writeCsv(final @Nonnull Path filepath, final @Nonnull Collection<String> data)
            throws IOException {
        try (var fileWriter = new BufferedWriter(new FileWriter(filepath.toFile(), Utils.ANSI))) {
            for (var line : data) {
                fileWriter.write(line);
                fileWriter.newLine();
            }
        }
    }
}