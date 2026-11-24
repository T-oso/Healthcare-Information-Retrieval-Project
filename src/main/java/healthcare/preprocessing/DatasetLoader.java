package healthcare.preprocessing;

import healthcare.models.Document;
import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;
import java.io.File;


public class DatasetLoader {
    private SparkSession spark;

    public DatasetLoader(SparkSession spark) {
        this.spark = spark;
    }

    public JavaRDD<Document> loadDocuments(String datasetPath) {

        JavaSparkContext javaSparkContext = JavaSparkContext.fromSparkContext(spark.sparkContext());

        JavaPairRDD<String, String> files = javaSparkContext.wholeTextFiles(datasetPath, 2);
        JavaRDD<Document> documents = files.map(file -> {

            String filePath = file._1();
            String content = file._2();

            String fileName = new File(filePath).getName();
            int dot = fileName.lastIndexOf('.');
            String id = (dot > 0) ? fileName.substring(0, dot) : fileName;

            return new Document(id, content);
        });

        return documents;
    }

}
