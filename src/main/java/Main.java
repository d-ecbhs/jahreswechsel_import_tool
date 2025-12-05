import ICD.AustriaICDImportFileGenerator;
import io.DataTypeDefinition;
import io.Utils;

import java.io.IOException;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

public class Main {
    
    public static void main(String[] args) throws Exception {

        var importDir = args[0];

        testICDCreator(importDir);
        
       /*//TODO build cli
        var ldfFile = Paths.get(importDir, "ldflist.dat").toString();
        var treelistFile = Paths.get(importDir, "treelist.dat").toString();
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        var year = cal.get(Calendar.YEAR) + 1;
        LDFCreator.createDrgAT20XxCsv(ldfFile, treelistFile, year);*/

    }
    
    private static void testICDCreator(String importDir) throws IOException {
       /* var mdbPath = Paths.get(importDir, "SYSTEMDATEN2026.mdb").toString(); 
        var additionalCodeDescriptions = Paths.get(importDir).toString() + "\\ICD_ADD_4.csv";
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        var year = cal.get(Calendar.YEAR) + 1;*/
      //  AustriaICDImportFileGenerator.createICD_AT_20xxCsvFile(mdbPath, additionalCodeDescriptions, year);
    }
    
    private static void testDBReader(String importDir) throws SQLException {
        var accessreader = new io.AccessReader(Paths.get(importDir, "SYSTEMDATEN2026.mdb").toString());

        try {
            accessreader.open();
            var data3Steller = accessreader.readTable("DIAGLIST - 3STELLER");
            var dataDiagList = accessreader.readTable("DIAGLIST");
            var dataChapter = accessreader.readTable("DIAGLIST - KAPITEL");
            Utils.print(data3Steller, 5);
            Utils.print(dataDiagList, 15);
            Utils.print(dataChapter);
        }
        catch (Exception ex) {
            accessreader.close();

            System.out.println("Error: " + ex.getMessage());
        }
    }
    private static void printRecords(List<HashMap<String, String>> records, DataTypeDefinition dataTypeDefinition) {
        for (var record : records) {
            printRecord(record, dataTypeDefinition);
        }
    }
    
    private static void printRecord(HashMap<String, String> record) {
        for (var entry : record.entrySet()) {
            System.out.print(entry.getKey() + ": " +  entry.getValue() + ", ");
        }
        System.out.println("\r");
    }
    private static void printRecord(HashMap<String, String> record, DataTypeDefinition dataTypeDefinition) {
        for (var column : dataTypeDefinition.getColumnDefinitions()) {
            System.out.print(record.get(column.name()) + ", ");
        }
        System.out.println("\r");
    }
}