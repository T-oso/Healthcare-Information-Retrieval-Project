package healthcare.indexing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import healthcare.models.Document;
import healthcare.preprocessing.Tokenizer;

public class PositionalIndex {

    private final Map<String, Map<String, List<Integer>>> index
            = new HashMap<>();

    public void addDocument(Document document, Tokenizer tokenizer) {
        List<String> words =
                tokenizer.tokenize(document.getContent());

        String docId = document.getId();

        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            int position = i + 1;

            index.putIfAbsent(word, new HashMap<>());

            index.get(word).putIfAbsent(docId, new ArrayList<>());

            index.get(word).get(docId).add(position);
        }
    }

    public Map<String, Map<String, List<Integer>>> getIndex() {
        return index;
    }
    public Map<String, List<Integer>> getPostings(String word) {
        return index.getOrDefault(word, new HashMap<>());
    }
}


