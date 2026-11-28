package healthcare.config;


import org.apache.spark.sql.SparkSession;

import static healthcare.utils.Constants.*;

public class SparkConfig {
    private SparkSession spark;
    public SparkSession createSparkSession(){
        if (spark == null) {
            spark = SparkSession.builder()
                    .appName(APP_NAME)
                    .master(MASTER)
                    .getOrCreate();
            spark.sparkContext().setLogLevel("ERROR");
        }
        return spark;
    }
    public void stopSparkSession() {
        if (spark != null) {
            spark.stop();
            spark = null;
        }
    }
}
