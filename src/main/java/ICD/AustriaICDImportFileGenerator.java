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

    private static final Charset ANSI = Charset.forName("Cp1252");
    private static final String OUTPUT_CSV_FILENAME = "ICD_AT_%d.csv";
    
    private static final String OUTPUT_CSV_FILENAME_MISSING_4LETTER = "ICD_AT_Missing4LetterDiagnosis.csv";
   // private static final String OUTPUT_CHAPTERS_CSV_FILENAME = "ICD_CHAPTER";
    // private static final String OUTPUT_CSV_FILENAME_AMB = "DRG_AT_Ambu_%d.csv";
    private static final String DELIMITER = ";";
    private static final CharSequence LEVEL_3_PREFIX = "LEVEL3";
    private static final CharSequence LEVEL_4_PREFIX = "LEVEL4";
    private static final char EN_DASH = '\u2013';
    private static final char MINUS = '-';
    private static final char CROSS = '†';
    private static final char PLUS = '+';

    public static void main(String[] args) throws ParseException {
        var commandLine = parseCommandLine(args);
        var inputFilePath = commandLine.getOptionValue("i");
        var outputFilePath = commandLine.getOptionValue("o");
        var additionalDiagnosesFilePath= commandLine.getOptionValue("a");

        var additionalDescriptions = readAdditonalDescriptionFile(additionalDiagnosesFilePath);

        try(var accessReader = new AccessReader(inputFilePath)) {
            var diagnoses = accessReader.readTable(ICDDataTypeDefinitions.DIAGLIST_TABLE);
            diagnoses.addColumn("Leaf", "Y");
            var missingcodes = missingCodes(diagnoses, additionalDescriptions);
            missingCodes2(diagnoses, additionalDescriptions);
            if (!missingcodes.isEmpty() && missingcodes.stream().anyMatch(code -> !additionalDescriptions.containsKey(code))) {
                writeCsv(OUTPUT_CSV_FILENAME_MISSING_4LETTER, missingcodes);
                System.out.println("Missing 4 letter codes found and exported to " + OUTPUT_CSV_FILENAME_MISSING_4LETTER);
                return;
            }

            var dataToWrite = new ArrayList<String>();
            var chapters = accessReader.readTable(ICDDataTypeDefinitions.CHAPTER_TABLE);
            dataToWrite.addAll(createChapters(chapters));

            var subChapters = accessReader.readTable(ICDDataTypeDefinitions.SUBCHAPTER_TABLE);
            dataToWrite.addAll(createSubChapters(subChapters));

   


            var diagnoses3Steller = accessReader.readTable(ICDDataTypeDefinitions.DIAGLIST_3STELLER_TABLE);
            dataToWrite.addAll(level3Diags(diagnoses3Steller, diagnoses));
            dataToWrite.addAll(level4Diags(diagnoses, additionalDescriptions));

            dataToWrite.addAll(diags3Steller(diagnoses3Steller, diagnoses));
            dataToWrite.addAll(otherDiagnoses(diagnoses, additionalDescriptions));


            //Utils.print(diagnoses, 10);
           // var calculatedDiagnoses = calculateExtraColumnsForICD(diagnoses);
           // Utils.print(calculatedDiagnoses, 10);

            writeCsv(outputFilePath, dataToWrite);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    
    private static CommandLine parseCommandLine(String[] args) throws ParseException {
        var options = createOptions();
        return new DefaultParser().parse(options, args);
    }

    private static Options createOptions() {
        return new Options()
                .addRequiredOption("i", "input" , true, "Official austrian Stammdaten catalog (.mdb)")
                .addRequiredOption("o", "output", true, "Set file (.csv)")
                .addOption("a", "additional", true, "Additional file containing missing diagnoses (.csv)");
    }
    

    private static HashMap<String, String> readAdditonalDescriptionFile(String filepath) {
        var result = new HashMap<String, String>();
        if (filepath == null) {
            return result;
        }
        
        try(var fileReader = new BufferedReader(new FileReader(new File(filepath),   Utils.ANSI))) {
            while(fileReader.ready()) {
                var line = fileReader.readLine();
                if (StringUtils.isBlank(line)) {
                    break;
                }
                var splitted = line.split(DELIMITER);
                var diagnosis = splitted[0];
                var description = splitted[1];
                result.put(diagnosis, description);
            }
        } catch (IOException e) {
            System.out.println("NO additional codes found!");
        }
        return result;
    }


    private static String sanitizeDescription(String description) {
        description = description.replace(CROSS, PLUS);
        description = description.replace(EN_DASH, MINUS);
        return description.replace(";", ":").trim();
    }
    
    private static String shorten(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
    
    private static Collection<String> createChapters(Table chapters) {
        var exportRows = new ArrayList<String>();
        final String CHAPTER = "CHAPTER";
        for(var row : chapters.rows()) {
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
        for(var row : subChapters.rows()) {
            String chapterNr = row.get("Unterkapitel").trim();
            String desc = shorten(sanitizeDescription(row.get("Beschreibung")),253);
            String exportRow = String.join(DELIMITER, GROUP, chapterNr.substring(0,2), chapterNr, desc);
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    private static final String DIAG_PREFIX = "DIAG";
    private static Collection<String> level3Diags(Table diag3Steller, Table diaglist) {
        var exportRows = new ArrayList<String>();
        for(var row : diag3Steller.rows()) {
            String diagNr = row.get("Diagnose");
            String unterkapitel = diaglist.rows().stream()
                    .filter(r -> r.get("Diagnose").startsWith(diagNr))
                    .map(r -> r.get("Unterkapitel"))
                    .findFirst().orElseThrow();
            String exportRow = String.join(";", LEVEL_3_PREFIX, unterkapitel, diagNr, shorten(sanitizeDescription(row.get("Bezeichnung")),253));
            exportRows.add(exportRow);
        }
        return exportRows;        
    }

    private static Collection<String> missingCodes2(Table diaglist, HashMap<String, String> providedDiags) {
        var parentCodeMap = new HashMap<>(providedDiags);
        for(var row : diaglist.rows().stream().sorted(Comparator.reverseOrder()).toList()) {
            var diagNr = row.get("Diagnose");
            var stelligkeit = getArity(diagNr);
            if (stelligkeit > 3) {
                var approximateCode = stelligkeit;
              /*  while(!parentCodeMap.containsKey(diagNr.substring(0, approximateCode)) && approximateCode > 3) {
                    if(!diagNr.substring(0, approximateCode).endsWith(".")) {
                        parentCodeMap.put(diagNr.substring(0, approximateCode), StringUtils.EMPTY);
                    }
                    approximateCode--;
                }*/
                var parent = removeDigit(diagNr);
            //    if (parentCodeMap.containsKey(removeDigit(parent))) {
             //       parentCodeMap.put(diagNr.substring(0,stelligkeit), parentCodeMap.get(diagNr.substring(0, stelligkeit)));
             //   }
                if (!parentCodeMap.containsKey(parent)) {
                    var useParent = StringUtils.EMPTY;
                    if (parent.contains(removeDigit(parent))) {
                        useParent = parentCodeMap.get(removeDigit(parent));
                    }
                    parentCodeMap.put(parent, useParent);

                }
            } else  {
                parentCodeMap.put(diagNr, diagNr);
            }

        }
        return parentCodeMap.entrySet().stream().filter(entry -> StringUtils.isBlank(entry.getValue())).map(Map.Entry::getKey).toList();
    }
    
    private static String removeDigit(final @NotNull String diagNr) {
        var shorterDiag = diagNr.substring(0, diagNr.length() - 1);
        if (shorterDiag.endsWith(".")) {
            return removeDigit(shorterDiag);
        }
        return shorterDiag;
    }

    private static Collection<String> missingCodes(Table diaglist, HashMap<String, String> providedDiags) {
        var parentCodeMap = new HashMap<>(providedDiags);
        for(var row : diaglist.rows().stream().sorted(Comparator.reverseOrder()).toList()) {
            var diagNr = row.get("Diagnose");
            var stelligkeit = getArity(diagNr);
            if (stelligkeit == 5) {
                var approximateCode = 5;
                while(!parentCodeMap.containsKey(diagNr.substring(0, approximateCode)) && approximateCode > 3) {
                  //  parentCodeMap.put(diagNr.substring(0, approximateCode), StringUtils.EMPTY);
                    approximateCode--;
                }
                if (parentCodeMap.containsKey(diagNr.substring(0, approximateCode))) {
                    parentCodeMap.put(diagNr.substring(0,5), parentCodeMap.get(diagNr.substring(0, approximateCode)));
                }
                if (!parentCodeMap.containsKey(diagNr.substring(0, 5))) {
                    parentCodeMap.put(diagNr.substring(0, 5), StringUtils.EMPTY);                

                }
            } else  {
                parentCodeMap.put(diagNr, diagNr);
            } 
            
        }   
        return parentCodeMap.entrySet().stream().filter(entry -> StringUtils.isBlank(entry.getValue())).map(Map.Entry::getKey).toList();
    }
    
    
    private static Collection<String> level4Diags(Table diaglist, HashMap<String, String> additionalCodes) {
        var exportRows = new ArrayList<String>();
        //alle 5 stelligen codes suchen (ohne punkt!)
        // dann die dazu passende übergeordnete Diagnose suchen (hat dann nur noch 4 stelligen Code)
        //deshalb suche von "unten" nach "oben"
        var diags5digitNumber = diaglist.rows().stream().filter(r -> r.get("Diagnose").length() == 6).map(r -> r.get("Diagnose").substring(0, 5)).toList();
        var relevantDiags = new TreeMap<String, String>(Collections.reverseOrder());

        relevantDiags.putAll(additionalCodes);
        diaglist.rows().stream().filter(r -> diags5digitNumber.contains(r.get("Diagnose"))).forEach(r -> relevantDiags.put(r.get("Diagnose"), r.get("Bezeichnung")));
      
        for(var entry : relevantDiags.entrySet()) {
            var code = entry.getKey();
            var description = sanitizeDescription(entry.getValue());
            var len = code.length();
            exportRows.add(String.format("%s;%s;%s;%s", LEVEL_4_PREFIX, code.substring(0,3),code.substring(0,Math.min(len,5)), description));
        }
        
        return exportRows;
    }

    

    private static Collection<String> diags3Steller(Table diag3Steller, Table diaglist) {
        var exportRows = new ArrayList<String>();
        String steller = "3";
        for(var row : diag3Steller.rows()) {
            String diagNr = row.get("Diagnose");
            var exactMatch = diaglist.rows().stream().filter(r -> r.get("Diagnose").equals(diagNr)).findFirst();
            var isLeaf = !exactMatch.isEmpty();
            var diag = diaglist.rows().stream().filter(r -> r.get("Diagnose").startsWith(diagNr)).findFirst().orElseThrow();
            var leaf =  isLeaf ? "Y": "N";
            if (isLeaf) {
                diag.put("Leaf", leaf);
            }
            String parent = diag.get("Unterkapitel");
            String codeSgbv = isLeaf ? diagNr : diagNr + ".-";
            String gender = diag.get("Geschlecht");
            String bezeichnung = sanitizeDescription(row.get("Bezeichnung"));
            String stationärErworben = diag.get("Stationär_erworben").equalsIgnoreCase("j") ? "1" : "";
            String rare = diag.get("Unwahrscheinlich");
            var artAmtl = isLeaf ? getArtAmtl(diag) : "V";
            String exportRow = String.join(";", DIAG_PREFIX, steller, parent, diagNr, codeSgbv, rare, gender, leaf, artAmtl, bezeichnung, stationärErworben);
            exportRows.add(exportRow);
        }
        return exportRows;
    }

    
    private static String findParent(final @NotNull String diagNr, final @NotNull HashMap<String, String> additionalCodes) {
        if(additionalCodes.containsKey(diagNr.substring(0,3))) {
            return diagNr.substring(0,3);
        }
        return getArity(diagNr) == 5 ? diagNr.substring(0,5) : diagNr.substring(0, 3);
    }
    
    private static Collection<String> otherDiagnoses(final @NotNull Table diagnoses,  final @NotNull HashMap<String, String> additionalCodes) {
        var exportRows = new ArrayList<String>();
        for(var additional : additionalCodes.entrySet()) {
            var diagNr = additional.getKey();
            var description = sanitizeDescription(additional.getValue());
            if (getArity(diagNr) < 3) {
                continue;
            }
            exportRows.add(String.join(";", DIAG_PREFIX, String.format("%d", getArity(diagNr)), removeDigit(diagNr), diagNr, diagNr,"","","N", "V", description, ""));
        }
        for(var diag : diagnoses.rows().stream().filter(row -> getArity(row.get(0)) > 3).toList()) {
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
            String exportRow = String.join(";", DIAG_PREFIX, arity, parent, diagNr, codeSgbv, rare, gender, leaf, artAmtl, bezeichnung, stationärErworben);
            exportRows.add(exportRow);        
        }
            
        return exportRows;
    }

    private static void writeCsv(String filename, Collection<String> data) throws IOException {
        var file = new File(filename);
        try(var fileWriter = new BufferedWriter(new FileWriter(file, Charset.forName("Cp1252"))))
        {
            for(var line : data) {
                fileWriter.write(line);
                fileWriter.newLine();
            }
        }
    }
    
    private static int getArity(final @NotNull String diagnosis) {
        return diagnosis.length() < 3 ? diagnosis.length() : diagnosis.length() -1;
    }
    
    private static String getArtAmtl(final @NotNull DataRow diagrow) {
        return (diagrow.get(0).startsWith("9") || diagrow.get(1).equals("*")) ? "O" : (diagrow.get(1).equals("!") ? "Z" : "P");
    }
   
    private static final String DiagNrColumn = "Diagnose";
    private static final String StellerColumn = "R";
    private static final String LeafColumn = "U"; 
    private static final String ArtAmtlColumn = "V";
    private static final String ParentColumn = "W";
    
    
    private static Table calculateExtraColumnsForICD(Table diagnoses) {
        var newColumns = List.of(DiagNrColumn,StellerColumn,"S","T",LeafColumn, ArtAmtlColumn, ParentColumn);
        var calculated = new Table(newColumns);
        for(var row : diagnoses.rows()) {
            var calcRow = new DataRow(newColumns);
            String diagNr = row.get(DiagNrColumn);
            calcRow.put(DiagNrColumn, diagNr);
            calcRow.put(StellerColumn, diagNr.length() > 3 ? String.valueOf(diagNr.length() - 1) : String.valueOf(diagNr.length()));
            calcRow.put("S", diagNr.substring(0,3)); //not used in makro?
            calcRow.put("T", diagNr.substring(0,Math.min(diagNr.length(),5))); //not used in makro?
            calcRow.put(LeafColumn, "Y");
            calcRow.put(ArtAmtlColumn, (diagNr.startsWith("9") || row.get(1).equals("*")) ? "O" : (row.get(1).equals("!") ? "Z" : "P"));
            calcRow.put(ParentColumn, (calcRow.get(StellerColumn).equals("3")) ? row.get("Unterkapitel") : (calcRow.get(StellerColumn).equals("4") ? calcRow.get("S") : calcRow.get("T")));
            calculated.addRow(calcRow);
        }
        return calculated;
    }


   
}