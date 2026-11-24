package healthcare.weighting;

import healthcare.indexing.PositionalIndex;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static healthcare.utils.Constants.TOTAL_DOCUMENTS;

public class IDFCalculator {

    public Map<String, Integer> calculateDF(PositionalIndex positionalIndex) {

        if (positionalIndex == null) {
            return Collections.emptyMap();
        }

        Map<String, Integer> df = new LinkedHashMap<>();

        for (String term : positionalIndex.getTerms()) {
            df.put(term, positionalIndex.getPostings(term).size());
        }

        return df;
    }

    public Map<String, Double> calculateIDF(Map<String, Integer> df) {
        return calculateIDF(df, TOTAL_DOCUMENTS);
    }

    public Map<String, Double> calculateIDF(Map<String, Integer> df, int totalDocuments) {

        if (df == null || df.isEmpty() || totalDocuments <= 0) {
            return Collections.emptyMap();
        }

        Map<String, Double> idf = new LinkedHashMap<>(Math.max(4, df.size() * 2));

        for (Map.Entry<String, Integer> entry : df.entrySet()) {

            Integer documentFrequency = entry.getValue();

            if (documentFrequency == null || documentFrequency <= 0) {
                idf.put(entry.getKey(), 0.0);
            } else {
                idf.put(entry.getKey(), Math.log10((double) totalDocuments / documentFrequency));
            }
        }

        return idf;
    }
}
