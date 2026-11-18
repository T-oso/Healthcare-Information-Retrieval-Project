
package healthcare.indexing;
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

    }}