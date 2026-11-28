package healthcare.ranking;

import java.util.Map;

public class SimilarityCalculator {


    public double calculateCosineSimilarity(Map<String, Double> normalizedQuery, Map<String, Double> normalizedDoc) {
        double dot = 0.0;
        for (Map.Entry<String, Double> entry : normalizedQuery.entrySet()) {
            dot += entry.getValue() * normalizedDoc.getOrDefault(entry.getKey(), 0.0);
        }
        return dot;
    }
}
