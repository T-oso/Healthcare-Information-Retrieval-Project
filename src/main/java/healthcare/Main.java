package healthcare;

import healthcare.config.SparkConfig;
import healthcare.models.Document;
import healthcare.preprocessing.DatasetLoader;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.sql.SparkSession;

public class Main {
    public static void main(String[] args) {

    SparkConfig config = new SparkConfig();
    SparkSession spark = config.createSparkSession();

    DatasetLoader loader = new DatasetLoader(spark);
    JavaRDD<Document> documents = loader.loadDocuments("src/main/resources/dataset");

    }
}
