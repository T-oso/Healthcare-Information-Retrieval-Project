package healthcare.preprocessing;

import healthcare.models.Document;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Loads the dataset into a Spark RDD.
 *
 * The files are read with java.nio and handed to Spark through parallelize(),
 * instead of JavaSparkContext.wholeTextFiles().
 *
 * Why: wholeTextFiles() goes through Hadoop's FileInputFormat, which on Windows
 * calls the native method NativeIO$Windows.access0() to check folder permissions.
 * That native method lives in hadoop.dll, which does not ship with the Maven
 * jars, so on any machine without winutils.exe and hadoop.dll installed the job
 * dies with UnsatisfiedLinkError before reading a single document. Reading ten
 * small text files with java.nio avoids Hadoop's file layer completely and
 * behaves identically on Windows, macOS and Linux.
 *
 * The returned JavaRDD<Document> is unchanged, so IndexBuilder and the rest of
 * the pipeline are unaffected.
 */
public class DatasetLoader {

    private SparkSession spark;

    public DatasetLoader(SparkSession spark) {
        this.spark = spark;
    }

    public JavaRDD<Document> loadDocuments(String datasetPath) {

        JavaSparkContext javaSparkContext = JavaSparkContext.fromSparkContext(spark.sparkContext());

        List<Document> documents = readTextFiles(datasetPath);

        return javaSparkContext.parallelize(documents, 2);
    }

    /** Reads every .txt file in the folder as one Document, ordered d1..d10. */
    private List<Document> readTextFiles(String datasetPath) {

        Path folder = Paths.get(datasetPath);
        List<Path> files = new ArrayList<>();

        try (Stream<Path> entries = Files.list(folder)) {
            entries.filter(Files::isRegularFile)
                   .filter(path -> path.getFileName().toString().endsWith(".txt"))
                   .forEach(files::add);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Could not read the dataset folder: " + folder.toAbsolutePath(), e);
        }

        if (files.isEmpty()) {
            throw new IllegalStateException(
                    "No .txt documents found in " + folder.toAbsolutePath());
        }

        // d2 before d10: compare the number, not the text
        files.sort(Comparator.comparingInt(path -> documentNumber(path.getFileName().toString())));

        List<Document> documents = new ArrayList<>();

        for (Path file : files) {

            String fileName = file.getFileName().toString();
            int dot = fileName.lastIndexOf('.');
            String id = (dot > 0) ? fileName.substring(0, dot) : fileName;

            try {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                documents.add(new Document(id, content));
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read document " + file.toAbsolutePath(), e);
            }
        }

        return documents;
    }

    private int documentNumber(String fileName) {
        String digits = fileName.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(digits);
    }
}
