package healthcare.indexing;

import scala.Tuple2;

import java.util.*;

public class PositionalIndex {

    private final Map<String, Map<String, List<Integer>>> index = new TreeMap<>();


    public PositionalIndex(List<Tuple2<String, Map<String, List<Integer>>>> collected) {
        for (Tuple2<String, Map<String, List<Integer>>> entry : collected) {

            Map<String, List<Integer>> docs = new TreeMap<>(
                    Comparator.comparingInt(id -> Integer.parseInt(id.substring(1))));
            docs.putAll(entry._2);
            index.put(entry._1, docs);
        }
    }


    public Map<String, List<Integer>> getPostings(String term) {
        return index.getOrDefault(term, Collections.emptyMap());
    }

    public Set<String> getTerms() {
        return index.keySet();
    }

    public Map<String, Map<String, List<Integer>>> getIndex() {
        return index;
    }
}