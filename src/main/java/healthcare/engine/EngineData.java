package healthcare.engine;

import healthcare.indexing.IndexBuilder;
import healthcare.indexing.PositionalIndex;
import healthcare.models.Document;
import healthcare.preprocessing.DatasetLoader;
import healthcare.retrieval.QueryProcessor;
import healthcare.weighting.IDFCalculator;
import healthcare.weighting.Normalizer;
import healthcare.weighting.TFCalculator;
import healthcare.weighting.TFIDFCalculator;
import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;

import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static healthcare.utils.Constants.DATASET_PATH;

public class EngineData {

    private static final Comparator<Document> BY_ID =
            Comparator.comparingInt((Document d) -> Integer.parseInt(d.getId().substring(1)));
    private static final Pattern CHUNK = Pattern.compile("\\d+|\\D+");

    public List<Document> documents;
    public Map<String, String> sources = new LinkedHashMap<>();
    public List<String> skippedFiles = new ArrayList<>();
    public boolean renamed;
    public int docCount;

    public PositionalIndex positionalIndex;
    public Map<String, Map<String, Integer>> tf;
    public Map<String, Map<String, Double>> weightedTF;
    public Map<String, Integer> df;
    public Map<String, Double> idf;
    public Map<String, Map<String, Double>> tfidf;
    public Map<String, Double> docLengths;
    public Map<String, Map<String, Double>> normalizedMatrix;
    public Set<String> docIds;
    public QueryProcessor queryProcessor;

    private EngineData() {}


    public static EngineData fromDefaultFolder(SparkSession spark) {
        List<Document> docs = new ArrayList<>(
                new DatasetLoader(spark).loadDocuments(DATASET_PATH).collect());
        docs.sort(BY_ID);

        Map<String, String> sources = new LinkedHashMap<>();
        for (Document d : docs) {
            sources.put(d.getId(), "default dataset");
        }
        return build(spark, docs, sources, false, new ArrayList<>());
    }


    public static EngineData fromFiles(SparkSession spark, List<File> files) {
        List<File> sorted = new ArrayList<>(files);
        sorted.sort((a, b) -> naturalCompare(
                a.getName().toLowerCase(Locale.ROOT), b.getName().toLowerCase(Locale.ROOT)));

        List<File> readable = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        for (File f : sorted) {
            if (!f.isFile() || f.isHidden()) continue;
            try {
                String text = Files.readString(f.toPath(), StandardCharsets.UTF_8);
                if (text.startsWith("\uFEFF")) text = text.substring(1);
                readable.add(f);
                texts.add(text);
            } catch (IOException e) {
                skipped.add(f.getName());
            }
        }


        boolean keepNames = !readable.isEmpty();
        Set<String> seen = new HashSet<>();
        List<String> bases = new ArrayList<>();
        for (File f : readable) {
            String base = baseName(f.getName()).toLowerCase(Locale.ROOT);
            bases.add(base);
            if (!base.matches("d\\d{1,9}") || !seen.add(base)) keepNames = false;
        }

        List<Document> docs = new ArrayList<>();
        Map<String, String> sources = new LinkedHashMap<>();
        for (int i = 0; i < readable.size(); i++) {
            String id = keepNames ? bases.get(i) : "d" + (i + 1);
            docs.add(new Document(id, texts.get(i)));
            sources.put(id, readable.get(i).getName());
        }
        docs.sort(BY_ID);

        return build(spark, docs, sources, !keepNames, skipped);
    }

    private static EngineData build(SparkSession spark, List<Document> docs,
                                    Map<String, String> sources, boolean renamed,
                                    List<String> skipped) {
        if (docs.isEmpty()) {
            throw new IllegalArgumentException("No readable text documents were found.");
        }

        EngineData d = new EngineData();
        d.documents = docs;
        d.sources = sources;
        d.renamed = renamed;
        d.skippedFiles = skipped;
        d.docCount = docs.size();


        JavaSparkContext jsc = JavaSparkContext.fromSparkContext(spark.sparkContext());
        JavaRDD<Document> rdd = jsc.parallelize(docs);
        JavaPairRDD<String, Map<String, List<Integer>>> indexRdd = new IndexBuilder().buildIndex(rdd);
        d.positionalIndex = new PositionalIndex(indexRdd.collect());


        d.tf = new TFCalculator().calculateTF(d.positionalIndex);

        IDFCalculator idfCalculator = new IDFCalculator();
        d.df = idfCalculator.calculateDF(d.positionalIndex);
        d.idf = idfCalculator.calculateIDF(d.df, d.docCount);

        TFIDFCalculator tfidfCalculator = new TFIDFCalculator();
        d.weightedTF = tfidfCalculator.calculateWeightedTF(d.tf);
        d.tfidf = tfidfCalculator.calculateTFIDF(d.weightedTF, d.idf);

        Normalizer normalizer = new Normalizer();
        d.docLengths = normalizer.calculateDocumentLengths(d.tfidf);
        d.normalizedMatrix = normalizer.normalizeMatrix(d.tfidf, d.docLengths);

        d.docIds = new TreeSet<>(
                Comparator.comparingInt((String id) -> Integer.parseInt(id.substring(1))));
        for (Document doc : docs) {
            d.docIds.add(doc.getId());
        }

        d.queryProcessor = new QueryProcessor(d.positionalIndex, d.idf, d.normalizedMatrix);
        return d;
    }

    private static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }


    private static int naturalCompare(String a, String b) {
        Matcher ma = CHUNK.matcher(a);
        Matcher mb = CHUNK.matcher(b);
        while (ma.find() && mb.find()) {
            String x = ma.group();
            String y = mb.group();
            int c = (Character.isDigit(x.charAt(0)) && Character.isDigit(y.charAt(0)))
                    ? new BigInteger(x).compareTo(new BigInteger(y))
                    : x.compareTo(y);
            if (c != 0) return c;
        }
        return Integer.compare(a.length(), b.length());
    }
}
