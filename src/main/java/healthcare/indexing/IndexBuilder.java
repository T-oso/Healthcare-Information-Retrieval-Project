package healthcare.indexing;

import healthcare.models.Document;
import healthcare.preprocessing.Tokenizer;
import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import scala.Tuple2;

import java.io.Serializable;
import java.util.*;

public class IndexBuilder implements Serializable {

    public JavaPairRDD<String, Map<String, List<Integer>>> buildIndex(JavaRDD<Document> documents) {
        return documents
                .flatMapToPair(doc -> {
                    List<String> tokens = new Tokenizer().tokenize(doc.getContent());
                    List<Tuple2<String, Tuple2<String, Integer>>> out = new ArrayList<>();
                    for (int i = 0; i < tokens.size(); i++) {
                        out.add(new Tuple2<>(tokens.get(i),
                                new Tuple2<>(doc.getId(), i + 1)));
                    }
                    return out.iterator();
                })
                .groupByKey()
                .mapValues(postings -> {
                    Map<String, List<Integer>> byDoc = new HashMap<>();
                    for (Tuple2<String, Integer> p : postings) {
                        byDoc.computeIfAbsent(p._1, k -> new ArrayList<>()).add(p._2);
                    }
                    byDoc.values().forEach(Collections::sort);
                    return byDoc;
                })

                .sortByKey();
    }
}
