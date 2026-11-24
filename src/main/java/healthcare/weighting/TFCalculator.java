package healthcare.weighting;

import healthcare.indexing.PositionalIndex;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TFCalculator {

    public Map<String, Map<String, Integer>> calculateTF(PositionalIndex positionalIndex) {

        if (positionalIndex == null) {
            return Collections.emptyMap();
        }

        Map<String, Map<String, Integer>> tf = new LinkedHashMap<>();

        for (String term : positionalIndex.getTerms()) {

            Map<String, List<Integer>> postings = positionalIndex.getPostings(term);
            Map<String, Integer> docTF = new LinkedHashMap<>(Math.max(4, postings.size() * 2));

            for (Map.Entry<String, List<Integer>> posting : postings.entrySet()) {
                List<Integer> positions = posting.getValue();
                docTF.put(posting.getKey(), positions == null ? 0 : positions.size());
            }

            tf.put(term, docTF);
        }

        return tf;
    }
}
