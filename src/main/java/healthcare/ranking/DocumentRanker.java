package healthcare.ranking;

import healthcare.models.SearchResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DocumentRanker {

    private final SimilarityCalculator similarityCalculator = new SimilarityCalculator();

    public List<SearchResult> rankDocuments(Set<String> matchedDocs, Map<String, Double> normalizedQuery, Map<String, Map<String, Double>> normalizedMatrix) {

        List<SearchResult> results = new ArrayList<>();

        for (String docId : matchedDocs) {

            Map<String, Double> docVector = new LinkedHashMap<>();
            for (String term : normalizedQuery.keySet()) {
                Map<String, Double> postings = normalizedMatrix.get(term);
                if (postings != null && postings.containsKey(docId)) {
                    docVector.put(term, postings.get(docId));
                }
            }

            double score = similarityCalculator.calculateCosineSimilarity(normalizedQuery, docVector);
            results.add(new SearchResult(docId, score));
        }


        results.sort((a, b) -> {
            int cmp = Double.compare(b.getScore(), a.getScore());
            if (cmp != 0) return cmp;
            return Integer.compare(Integer.parseInt(a.getDocId().substring(1)), Integer.parseInt(b.getDocId().substring(1)));
        });

        return results;
    }
}