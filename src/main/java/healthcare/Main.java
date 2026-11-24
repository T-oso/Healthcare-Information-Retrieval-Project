package healthcare;

import healthcare.config.SparkConfig;
import healthcare.indexing.IndexBuilder;
import healthcare.indexing.PositionalIndex;
import healthcare.models.Document;
import healthcare.preprocessing.DatasetLoader;
import healthcare.preprocessing.Tokenizer;
import healthcare.retrieval.QueryProcessor;
import healthcare.utils.ResultPrinter;
import healthcare.weighting.IDFCalculator;
import healthcare.weighting.Normalizer;
import healthcare.weighting.TFCalculator;
import healthcare.weighting.TFIDFCalculator;

import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.sql.SparkSession;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static healthcare.utils.Constants.DATASET_PATH;
import static healthcare.utils.Constants.PHRASE_1;
import static healthcare.utils.Constants.PHRASE_2;

public class Main {

    public static void main(String[] args) {

        SparkConfig sparkConfig = new SparkConfig();
        SparkSession spark = sparkConfig.createSparkSession();

        try {

            JavaRDD<Document> documents = new DatasetLoader(spark).loadDocuments(DATASET_PATH);


            JavaPairRDD<String, Map<String, List<Integer>>> indexRdd =
                    new IndexBuilder().buildIndex(documents);
            PositionalIndex positionalIndex = new PositionalIndex(indexRdd.collect());


            Map<String, Map<String, Integer>> tf = new TFCalculator().calculateTF(positionalIndex);


            IDFCalculator idfCalculator = new IDFCalculator();
            Map<String, Integer> df = idfCalculator.calculateDF(positionalIndex);
            Map<String, Double> idf = idfCalculator.calculateIDF(df);


            TFIDFCalculator tfidfCalculator = new TFIDFCalculator();
            Map<String, Map<String, Double>> weightedTF = tfidfCalculator.calculateWeightedTF(tf);
            Map<String, Map<String, Double>> tfidf = tfidfCalculator.calculateTFIDF(weightedTF, idf);


            Normalizer normalizer = new Normalizer();
            Map<String, Double> docLengths = normalizer.calculateDocumentLengths(tfidf);
            Map<String, Map<String, Double>> normalizedMatrix =
                    normalizer.normalizeMatrix(tfidf, docLengths);


            ResultPrinter printer = new ResultPrinter();
            Set<String> docIds = printer.getDocIds(positionalIndex);

            printer.printPositionalIndex(positionalIndex);
            printer.printMatrix("RAW TF MATRIX", tf, docIds);
            printer.printMatrix("WEIGHTED TF MATRIX: 1 + log10(TF)", weightedTF, docIds);
            printer.printDFIDF(df, idf);
            printer.printMatrix("TF-IDF MATRIX", tfidf, docIds);
            printer.printVectorLengths(docLengths);
            printer.printMatrix("NORMALIZED TF-IDF MATRIX", normalizedMatrix, docIds);


            QueryProcessor qp = new QueryProcessor(positionalIndex, idf, normalizedMatrix);
            Tokenizer tokenizer = new Tokenizer();


            printer.printPhraseMatches(PHRASE_1, qp.getPhraseMatches(PHRASE_1),
                    tokenizer.tokenize(PHRASE_1).size());
            printQueryVector(printer, tfidfCalculator, normalizer, tokenizer, idf,
                    PHRASE_1, PHRASE_1);
            printer.printSearchResults(PHRASE_1, qp.processQuery(PHRASE_1));


            printer.printPhraseMatches(PHRASE_2, qp.getPhraseMatches(PHRASE_2),
                    tokenizer.tokenize(PHRASE_2).size());
            printQueryVector(printer, tfidfCalculator, normalizer, tokenizer, idf,
                    PHRASE_2, PHRASE_2);
            printer.printSearchResults(PHRASE_2, qp.processQuery(PHRASE_2));


            String andTitle = PHRASE_1 + " AND " + PHRASE_2;
            printQueryVector(printer, tfidfCalculator, normalizer, tokenizer, idf,
                    andTitle, PHRASE_1 + " " + PHRASE_2);
            printer.printSearchResults(andTitle,
                    qp.processBooleanQuery(PHRASE_1, "AND", PHRASE_2));


            String andNotTitle = PHRASE_1 + " AND NOT " + PHRASE_2;
            printQueryVector(printer, tfidfCalculator, normalizer, tokenizer, idf,
                    andNotTitle, PHRASE_1);
            printer.printSearchResults(andNotTitle,
                    qp.processBooleanQuery(PHRASE_1, "AND NOT", PHRASE_2));

        } finally {
            sparkConfig.stopSparkSession();
        }
    }


    private static void printQueryVector(ResultPrinter printer, TFIDFCalculator tfidfCalculator, Normalizer normalizer, Tokenizer tokenizer, Map<String, Double> idf, String title, String rankingText) {

        List<String> terms = tokenizer.tokenize(rankingText);
        Map<String, Double> queryVector = tfidfCalculator.calculateQueryTFIDF(terms, idf);
        Map<String, Double> normalizedQuery = normalizer.normalizeVector(queryVector);
        double length = normalizer.calculateVectorLength(queryVector);

        printer.printQueryVector(title, queryVector, normalizedQuery, length);
    }
}