package healthcare.config;


import org.apache.spark.sql.SparkSession;

import static healthcare.utils.Constants.*;

public class SparkConfig {
    public SparkSession createSparkSession(){
         SparkSession spark = SparkSession.builder()
                 .appName(APP_NAME)
                 .master(MASTER)
                 .getOrCreate();
         return spark;
    }
}
