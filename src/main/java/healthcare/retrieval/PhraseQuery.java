package healthcare.retrieval;

import healthcare.indexing.PositionalIndex;
import healthcare.preprocessing.Tokenizer;
import java.util.*;

public class PhraseQuery {
    private final Tokenizer tokenizer = new Tokenizer();

    public Map<String, List<Integer>> searchPhrase(String phraseQuery, PositionalIndex positionalIndex){
        Map<String, List<Integer>> results = new LinkedHashMap<>();
        List<String> termsList = tokenizer.tokenize(phraseQuery);

        if (termsList == null || termsList.isEmpty()) {
            return results;
        }
        Map<String, List<Integer>> firstWordPostingList= positionalIndex.getPostings(termsList.get(0));
        if (firstWordPostingList.isEmpty()) {
            return results;
        }
        for (Map.Entry<String, List<Integer>> entryPostingList :firstWordPostingList.entrySet()) {
            String documentID = entryPostingList.getKey();
            List<Integer> firstWordPositionInThisDocument= entryPostingList.getValue();
            List<Integer> matchPositions = new ArrayList<>();

            for (int position: firstWordPositionInThisDocument) {
                boolean isMatch = true;
                for (int i = 1; i < termsList.size(); i++) {
                    String nextTerm= termsList.get(i);
                    Map<String, List<Integer>> getNextTermPosting= positionalIndex.getPostings(nextTerm);
                    List<Integer> getPositionalIndexInTheSameDocument= getNextTermPosting.get(documentID);

                    if (getPositionalIndexInTheSameDocument== null || !getPositionalIndexInTheSameDocument.contains(position+ i)) {
                        isMatch = false;
                        break;
                    }
                }
                if (isMatch) {
                    matchPositions.add(position);
                }
            }
            if (!matchPositions.isEmpty()) {
                results.put(documentID, matchPositions);
            }
        }
        return results;
    }
}
