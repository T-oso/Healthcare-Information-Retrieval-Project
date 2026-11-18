package healthcare.preprocessing;

import healthcare.models.Document;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.sql.SparkSession;
import scala.reflect.io.File;


public class DatasetLoader {
    private SparkSession spark;

    public DatasetLoader(SparkSession spark) {
        this.spark = spark;
    }


}

