package healthcare;

import healthcare.config.SparkConfig;
import healthcare.indexing.IndexBuilder;
import healthcare.indexing.PositionalIndex;
import healthcare.models.Document;
import healthcare.preprocessing.DatasetLoader;
import healthcare.preprocessing.Tokenizer;
import healthcare.utils.Constants;
import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.sql.SparkSession;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {

        SparkSession spark = new SparkConfig().createSparkSession();

        JavaRDD<Document> documents =
                new DatasetLoader(spark).loadDocuments(Constants.DATASET_PATH);




        System.out.println("=== Assigned Dataset ===");
        System.out.println("File\tExact document text\tWord count");

        documents.collect().stream()
                .sorted(Comparator.comparingInt(d -> Integer.parseInt(d.getId().substring(1))))
                .forEach(d -> {
                    int count = new Tokenizer().tokenize(d.getContent()).size();
                    System.out.println(d.getId() + "\t" + d.getContent().trim() + "\t" + count);
                });

        JavaPairRDD<String, Map<String, List<Integer>>> rdd = new IndexBuilder().buildIndex(documents);
        PositionalIndex positionalIndex = new PositionalIndex(rdd.collect());


        System.out.println("\n\n=== Positional Index ===");
        System.out.println("Term\tDocument IDs and positions");
        for (Map.Entry<String, Map<String, List<Integer>>> t : positionalIndex.getIndex().entrySet()) {
            String docs = t.getValue().entrySet().stream()
                    .map(d -> d.getKey() + ": " + d.getValue().toString().replaceAll("[\\[\\]]", ""))
                    .collect(Collectors.joining("; "));
            System.out.println(t.getKey() + "\t" + docs);
        }

        spark.stop();
    }
}