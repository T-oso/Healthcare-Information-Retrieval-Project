/*
package healthcare.retrieval;

import healthcare.indexing.PositionalIndex;
import healthcare.models.SearchResult;
import healthcare.preprocessing.Tokenizer;
import healthcare.ranking.DocumentRanker;
import healthcare.weighting.Normalizer;
import healthcare.weighting.TFIDFCalculator;

import java.util.*;

public class QueryProcessor {

    private PositionalIndex index;
    private Map<String, Double> idf;
    private Map<String, Map<String, Double>> normalizedMatrix;

    public QueryProcessor(PositionalIndex index,
                          Map<String, Double> idf,
                          Map<String, Map<String, Double>> normalizedMatrix) {
        this.index = index;
        this.idf = idf;
        this.normalizedMatrix = normalizedMatrix;
    }

    public List<SearchResult> processQuery(String query) {
        List<String> queryTerms = new Tokenizer().tokenize(query);

        Set<String> candidateDocs = new TreeSet<>();
        for (String term : queryTerms) {
            candidateDocs.addAll(index.getPostings(term).keySet());
        }

        Map<String, Double> queryTfIdf = new TFIDFCalculator().calculateQueryTFIDF(queryTerms, idf);
        Map<String, Double> normalizedQuery = new Normalizer().normalizeVector(queryTfIdf);

        return new DocumentRanker().rankDocuments(candidateDocs, normalizedQuery, normalizedMatrix);
    }

    public List<SearchResult> processBooleanQuery(String query1, String operator, String query2) {
        Set<String> docs1 = getPhraseMatches(query1).keySet();
        Set<String> docs2 = getPhraseMatches(query2).keySet();

        String op = operator == null ? "" : operator.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s_]+", "");

        Set<String> candidateDocs;
        String rankingText;
        if (op.equals("AND")) {
            candidateDocs = new BooleanQuery().AND(docs1, docs2);
            rankingText = query1 + " " + query2;
        } else if (op.equals("ANDNOT") || op.equals("NOT")) {
            candidateDocs = new BooleanQuery().ANDNOT(docs1, docs2);
            rankingText = query1;
        } else {
            return new ArrayList<>();
        }

        List<String> queryTerms = new Tokenizer().tokenize(rankingText);
        Map<String, Double> queryTfIdf = new TFIDFCalculator().calculateQueryTFIDF(queryTerms, idf);
        Map<String, Double> normalizedQuery = new Normalizer().normalizeVector(queryTfIdf);

        return new DocumentRanker().rankDocuments(candidateDocs, normalizedQuery, normalizedMatrix);
    }

    public Map<String, List<Integer>> getPhraseMatches(String phrase) {
        return new PhraseQuery().searchPhrase(phrase, index);
    }
}
 */