package healthcare.weighting;


import healthcare.indexing.PositionalIndex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static healthcare.utils.Constants.TOTAL_DOCUMENTS;

public class IDFCalculator {

    public Map<String, Integer> calculateDF(PositionalIndex positionalIndex) {

        Map<String, Integer> df = new LinkedHashMap<>();

        for (Map.Entry<String, Map<String, List<Integer>>> termEntry : positionalIndex.getIndex().entrySet()) {

            df.put(termEntry.getKey(), termEntry.getValue().size());
        }

        return df;
    }

    public Map<String, Double> calculateIDF(Map<String, Integer> df) {

        Map<String, Double> idf = new LinkedHashMap<>();

        for (Map.Entry<String, Integer> entry : df.entrySet()) {
            idf.put(entry.getKey(), Math.log10((double) TOTAL_DOCUMENTS / entry.getValue()));
        }

        return idf;
    }
    public Map<String, Double> calculateIDF(Map<String, Integer> df, int totalDocs) {
        Map<String, Double> idf = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : df.entrySet()) {
            idf.put(entry.getKey(), Math.log10((double) totalDocs / entry.getValue()));
        }
        return idf;
    }
}