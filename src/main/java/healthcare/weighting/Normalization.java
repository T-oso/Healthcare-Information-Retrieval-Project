package healthcare.weighting;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public class Normalization {

    public double calculateVectorLength(Map<String, Double> vector) {
        double sum = 0.0;
        for (double weight : vector.values()) {
            sum += weight * weight;
        }
        return Math.sqrt(sum);
    }

    public Map<String, Double> calculateDocumentLengths(
            Map<String, Map<String, Double>> tfidf) {
        Map<String, Double> squares = new TreeMap<>(
                Comparator.comparingInt((String id) -> Integer.parseInt(id.substring(1))));

        for (Map<String, Double> docScores : tfidf.values()) {
            for (Map.Entry<String, Double> entry : docScores.entrySet()) {
                squares.merge(entry.getKey(),
                        entry.getValue() * entry.getValue(), Double::sum);
            }
        }

        Map<String, Double> lengths = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : squares.entrySet()) {
            lengths.put(entry.getKey(), Math.sqrt(entry.getValue()));
        }
        return lengths;
    }

    public Map<String, Map<String, Double>> normalizeMatrix(
            Map<String, Map<String, Double>> tfidf,
            Map<String, Double> docLengths) {
        Map<String, Map<String, Double>> normalized = new LinkedHashMap<>();

        for (Map.Entry<String, Map<String, Double>> termEntry : tfidf.entrySet()) {
            Map<String, Double> normalizedDocScores = new LinkedHashMap<>();

            for (Map.Entry<String, Double> docEntry : termEntry.getValue().entrySet()) {
                double length = docLengths.getOrDefault(docEntry.getKey(), 0.0);
                normalizedDocScores.put(docEntry.getKey(),
                        length != 0 ? docEntry.getValue() / length : 0.0);
            }

            normalized.put(termEntry.getKey(), normalizedDocScores);
        }

        return normalized;
    }

    public Map<String, Double> normalizeVector(Map<String, Double> vector) {
        double length = calculateVectorLength(vector);
        Map<String, Double> normalized = new LinkedHashMap<>();

        for (Map.Entry<String, Double> entry : vector.entrySet()) {
            normalized.put(entry.getKey(), length != 0 ? entry.getValue() / length : 0.0);
        }

        return normalized;
    }
}