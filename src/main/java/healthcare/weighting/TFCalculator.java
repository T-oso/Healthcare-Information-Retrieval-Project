package healthcare.weighting;

import healthcare.indexing.PositionalIndex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TFCalculator {

    public Map<String, Map<String, Integer>> calculateTF(PositionalIndex positionalIndex) {

        Map<String, Map<String, Integer>> tf = new LinkedHashMap<>();

        for (Map.Entry<String, Map<String, List<Integer>>> termEntry
                : positionalIndex.getIndex().entrySet()) {

            Map<String, Integer> docTF = new LinkedHashMap<>();

            for (Map.Entry<String, List<Integer>> docEntry : termEntry.getValue().entrySet()) {

                docTF.put(docEntry.getKey(), docEntry.getValue().size());
            }

            tf.put(termEntry.getKey(), docTF);
        }

        return tf;
    }
}