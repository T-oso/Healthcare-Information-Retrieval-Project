package healthcare.weighting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TFIDFCalculator {

    public Map<String, Map<String, Double>> calculateWeightedTF(
            Map<String, Map<String, Integer>> tf) {

        Map<String, Map<String, Double>> weightedTF = new LinkedHashMap<>();

        for (Map.Entry<String, Map<String, Integer>> termEntry : tf.entrySet()) {
            Map<String, Double> docWeights = new LinkedHashMap<>();

            for (Map.Entry<String, Integer> docEntry : termEntry.getValue().entrySet()) {
                int rawTF = docEntry.getValue();
                double weight = rawTF > 0 ? 1 + Math.log10(rawTF) : 0.0;
                docWeights.put(docEntry.getKey(), weight);
            }

            weightedTF.put(termEntry.getKey(), docWeights);
        }

        return weightedTF;
    }

    public Map<String, Map<String, Double>> calculateTFIDF(
            Map<String, Map<String, Double>> weightedTF,
            Map<String, Double> idf) {
        Map<String, Map<String, Double>> tfidf = new LinkedHashMap<>();

        for (Map.Entry<String, Map<String, Double>> termEntry : weightedTF.entrySet()) {
            double idfValue = idf.getOrDefault(termEntry.getKey(), 0.0);
            Map<String, Double> docTFIDF = new LinkedHashMap<>();

            for (Map.Entry<String, Double> docEntry : termEntry.getValue().entrySet()) {
                docTFIDF.put(docEntry.getKey(), docEntry.getValue() * idfValue);
            }

            tfidf.put(termEntry.getKey(), docTFIDF);
        }

        return tfidf;
    }

    public Map<String, Double> calculateQueryTFIDF(
            List<String> queryTerms,
            Map<String, Double> idf) {

        Map<String, Integer> queryTF = new LinkedHashMap<>();
        for (String term : queryTerms) {
            queryTF.merge(term, 1, Integer::sum);
        }

        Map<String, Double> queryVector = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : queryTF.entrySet()) {
            Double idfValue = idf.get(entry.getKey());
            if (idfValue != null) {
                queryVector.put(entry.getKey(), (1 + Math.log10(entry.getValue())) * idfValue);
            }
        }

        return queryVector;
    }
}