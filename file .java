import java.io.*;
import java.util.*;

class file{

    public static void main(String[] args) {
        String masterFile = "master_file.csv";
        String changedFile = "changes_file.csv";
        String outputFile = "output_diff.txt";

        try {
            List<Map<String, String>> masterData = readCSVToListOfMaps(masterFile);
            List<Map<String, String>> changedData = readCSVToListOfMaps(changedFile);

            Map<String, Map<String, String>> masterMap = mapBySAIL_PERNO(masterData);
            Map<String, Map<String, String>> changedMap = mapBySAIL_PERNO(changedData);

            List<String> differences = getDifferences(masterMap, changedMap);
            writeToFile(differences, outputFile);

            System.out.println("Comparison complete. Differences written to: " + outputFile);
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private static List<Map<String, String>> readCSVToListOfMaps(String filePath) throws IOException {
        List<Map<String, String>> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String[] headers = br.readLine().split(",");
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",", -1); 
                Map<String, String> map = new HashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    map.put(headers[i].trim(), i < values.length ? values[i].trim() : "");
                }
                list.add(map);
            }
        }
        return list;
    }

    private static Map<String, Map<String, String>> mapBySAIL_PERNO(List<Map<String, String>> dataList) {
        Map<String, Map<String, String>> result = new HashMap<>();
        for (Map<String, String> entry : dataList) {
            String perno = entry.get("SAIL_PERNO");
            if (perno != null && !perno.isEmpty()) {
                result.put(perno, entry);
            }
        }
        return result;
    }

    private static List<String> getDifferences(Map<String, Map<String, String>> master,
                                               Map<String, Map<String, String>> changed) {
        List<String> diffs = new ArrayList<>();

        for (String perno : master.keySet()) {
            if (changed.containsKey(perno)) {
                Map<String, String> original = master.get(perno);
                Map<String, String> modified = changed.get(perno);
                int changeCount = 0;
                StringBuilder changeDetails = new StringBuilder();

                for (String key : original.keySet()) {
                    if (key.equals("SAIL_PERNO")) continue;
                    String valOriginal = original.getOrDefault(key, "");
                    String valChanged = modified.getOrDefault(key, "");
                    if (!valOriginal.equals(valChanged)) {
                        changeCount++;
                        changeDetails.append("SAIL_PERNO: ").append(perno)
                                .append(" | Field: ").append(key)
                                .append(" | Old: ").append(valOriginal)
                                .append(" | New: ").append(valChanged)
                                .append(System.lineSeparator());
                    }
                }

                if (changeCount > 0) {
                    diffs.add("SAIL_PERNO: " + perno + " | Total Changes: " + changeCount);
                    diffs.add(changeDetails.toString().trim());
                }
            }
        }

        return diffs;
    }

    private static void writeToFile(List<String> lines, String filename) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            for (String line : lines) {
                bw.write(line);
                bw.newLine();
            }
        }
    }
}