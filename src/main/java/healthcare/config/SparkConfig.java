package healthcare.config;


import org.apache.spark.sql.SparkSession;

import static healthcare.utils.Constants.*;

public class SparkConfig {
    public SparkSession createSparkSession(){
         SparkSession spark = SparkSession.builder()
                 .appName(APP_NAME)
                 .master(MASTER)
                 .getOrCreate();
        spark.sparkContext().setLogLevel("ERROR");
        return spark;
    }
}
