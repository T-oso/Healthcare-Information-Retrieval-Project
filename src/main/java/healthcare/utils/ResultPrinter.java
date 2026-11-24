package healthcare.utils;

import healthcare.indexing.PositionalIndex;
import healthcare.models.SearchResult;

import java.util.*;

import static healthcare.utils.Constants.DECIMAL_FORMAT;

public class ResultPrinter {


    public Set<String> getDocIds(PositionalIndex positionalIndex) {
        Set<String> ids = new TreeSet<>(
                Comparator.comparingInt((String id) -> Integer.parseInt(id.substring(1))));
        for (Map<String, List<Integer>> postings : positionalIndex.getIndex().values()) {
            ids.addAll(postings.keySet());
        }
        return ids;
    }

    private void printTitle(String title) {
        System.out.println();
        System.out.println("=".repeat(70));
        System.out.println(title);
        System.out.println("=".repeat(70));
    }


    public void printPositionalIndex(PositionalIndex positionalIndex) {
        printTitle("POSITIONAL INDEX");
        for (Map.Entry<String, Map<String, List<Integer>>> term : positionalIndex.getIndex().entrySet()) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, List<Integer>> doc : term.getValue().entrySet()) {
                if (sb.length() > 0) sb.append("; ");
                sb.append(doc.getKey()).append(": ");
                sb.append(String.join(", ",
                        doc.getValue().stream().map(String::valueOf).toArray(String[]::new)));
            }
            System.out.printf("%-14s %s%n", term.getKey(), sb);
        }
    }

    public void printMatrix(String title, Map<String, ? extends Map<String, ? extends Number>> matrix, Set<String> docIds) {
        printTitle(title);

        System.out.printf("%-14s", "Term");
        for (String docId : docIds) {
            System.out.printf("%9s", docId);
        }
        System.out.println();

        for (Map.Entry<String, ? extends Map<String, ? extends Number>> row : matrix.entrySet()) {
            System.out.printf("%-14s", row.getKey());
            for (String docId : docIds) {
                Number value = row.getValue().get(docId);
                String cell = (value == null || value.doubleValue() == 0.0)
                        ? "0"
                        : String.format(DECIMAL_FORMAT, value.doubleValue());
                System.out.printf("%9s", cell);
            }
            System.out.println();
        }
    }

    public void printDFIDF(Map<String, Integer> df, Map<String, Double> idf) {
        printTitle("DF AND IDF");
        System.out.printf("%-14s %5s %12s%n", "Term", "DF", "IDF");
        for (Map.Entry<String, Integer> entry : df.entrySet()) {
            System.out.printf("%-14s %5d %12s%n",
                    entry.getKey(),
                    entry.getValue(),
                    String.format(DECIMAL_FORMAT, idf.get(entry.getKey())));
        }
    }

    public void printVectorLengths(Map<String, Double> docLengths) {
        printTitle("DOCUMENT VECTOR LENGTHS");
        System.out.printf("%-10s %s%n", "Document", "Length");
        for (Map.Entry<String, Double> entry : docLengths.entrySet()) {
            System.out.printf("%-10s %s%n", entry.getKey(),
                    String.format(DECIMAL_FORMAT, entry.getValue()));
        }
    }


    public void printPhraseMatches(String phrase,
                                   Map<String, List<Integer>> matches,
                                   int phraseLength) {
        printTitle("PHRASE QUERY: \"" + phrase + "\"");

        if (matches.isEmpty()) {
            System.out.println("No matching documents.");
            return;
        }

        System.out.printf("%-10s %-18s %s%n", "Document", "Start positions", "Token ranges");
        for (Map.Entry<String, List<Integer>> entry : matches.entrySet()) {
            List<String> starts = new ArrayList<>();
            List<String> ranges = new ArrayList<>();
            for (int start : entry.getValue()) {
                starts.add(String.valueOf(start));
                ranges.add(start + "-" + (start + phraseLength - 1));
            }
            System.out.printf("%-10s %-18s %s%n", entry.getKey(),
                    String.join(", ", starts), String.join(", ", ranges));
        }
    }


    public void printQueryVector(String title, Map<String, Double> queryTfIdf, Map<String, Double> normalizedQuery, double length) {
        printTitle("QUERY VECTOR: " + title);
        System.out.println("Query vector length = " + String.format("%.6f", length));
        System.out.printf("%-14s %12s %12s%n", "Term", "TF-IDF", "Normalized");
        for (Map.Entry<String, Double> entry : queryTfIdf.entrySet()) {
            System.out.printf("%-14s %12s %12s%n", entry.getKey(),
                    String.format(DECIMAL_FORMAT, entry.getValue()),
                    String.format(DECIMAL_FORMAT, normalizedQuery.get(entry.getKey())));
        }
    }

    public void printSearchResults(String title, List<SearchResult> results) {
        printTitle("RESULTS: " + title);

        if (results.isEmpty()) {
            System.out.println("No matching documents.");
            return;
        }

        System.out.printf("%-10s %s%n", "Document", "Similarity");
        List<String> ranking = new ArrayList<>();
        for (SearchResult result : results) {
            System.out.printf("%-10s %s%n", result.getDocId(),
                    String.format(DECIMAL_FORMAT, result.getScore()));
            ranking.add(result.getDocId());
        }
        System.out.println("Ranking (highest similarity first): " + String.join(" > ", ranking));
    }
}
