package healthcare.ranking;

import java.util.Map;

public class SimilarityCalculator {

    public double calculateCosineSimilarity(Map<String, Double> normalizedQuery,
                                            Map<String, Double> normalizedDoc) {

        if (normalizedQuery == null || normalizedDoc == null
                || normalizedQuery.isEmpty() || normalizedDoc.isEmpty()) {
            return 0.0;
        }

        Map<String, Double> smaller =
                normalizedQuery.size() <= normalizedDoc.size() ? normalizedQuery : normalizedDoc;
        Map<String, Double> larger =
                smaller == normalizedQuery ? normalizedDoc : normalizedQuery;

        double dot = 0.0;

        for (Map.Entry<String, Double> entry : smaller.entrySet()) {

            Double weight = entry.getValue();
            Double otherWeight = larger.get(entry.getKey());

            if (weight != null && otherWeight != null) {
                dot += weight * otherWeight;
            }
        }

        return dot;
    }
}
