package healthcare;

import healthcare.config.SparkConfig;
import healthcare.preprocessing.DatasetLoader;
import org.apache.spark.sql.SparkSession;

public class main {
    public static void main(String[] args) {

    SparkConfig config = new SparkConfig();
    SparkSession spark = config.createSparkSession();

    DatasetLoader loader = new DatasetLoader(spark);

}
}
