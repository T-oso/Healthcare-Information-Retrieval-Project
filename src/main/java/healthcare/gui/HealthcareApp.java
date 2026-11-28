package healthcare.gui;

import healthcare.config.SparkConfig;
import healthcare.engine.EngineData;
import healthcare.models.Document;
import healthcare.models.SearchResult;
import healthcare.preprocessing.Tokenizer;
import healthcare.retrieval.QueryProcessor;
import healthcare.weighting.Normalizer;
import healthcare.weighting.TFIDFCalculator;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static healthcare.utils.Constants.*;

public class HealthcareApp extends Application {

    private static final Pattern AND_NOT = Pattern.compile("(?i)^(.*?)\\s+AND\\s+NOT\\s+(.*)$");
    private static final Pattern AND = Pattern.compile("(?i)^(.*?)\\s+AND\\s+(.*)$");

    private final SparkConfig sparkConfig = new SparkConfig();
    private final Tokenizer tokenizer = new Tokenizer();
    private final TFIDFCalculator tfidfCalculator = new TFIDFCalculator();
    private final Normalizer normalizer = new Normalizer();

    private Stage stage;
    private EngineData data;

    private TabPane tabs;
    private Tab searchTab;
    private TextField searchField;
    private Button searchButton, clearButton, importFolderButton, importFilesButton;
    private final Label datasetLabel = new Label("No dataset loaded");
    private final Label statusLabel = new Label("Starting...");
    private final ProgressIndicator progress = new ProgressIndicator();

    private Label summaryLabel, vectorLengthLabel, rankingLabel;
    private TableView<String[]> phraseTable, vectorTable, resultsTable;



    @Override
    public void start(Stage stage) {
        this.stage = stage;

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        VBox top = new VBox(buildHeader(), buildSearchCard());
        root.setTop(top);

        tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        searchTab = new Tab("Search", buildSearchPane());
        tabs.getTabs().add(searchTab);
        BorderPane.setMargin(tabs, new Insets(6, 16, 10, 16));
        root.setCenter(tabs);

        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1250, 800);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setTitle("Information Storage and Retrieval - Healthcare");
        stage.setScene(scene);
        stage.show();

        loadDataset("Loading default dataset...",
                () -> EngineData.fromDefaultFolder(sparkConfig.createSparkSession()));
    }

    @Override
    public void stop() {
        sparkConfig.stopSparkSession();
    }


    private HBox buildHeader() {
        Label title = new Label("Information Retrieval System");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Positional Index  |  TF-IDF  |  Phrase & Boolean queries  |  Cosine ranking");
        subtitle.getStyleClass().add("app-subtitle");
        VBox titles = new VBox(2, title, subtitle);

        importFolderButton = new Button("Import Folder");
        importFolderButton.getStyleClass().add("header-button");
        importFolderButton.setOnAction(e -> chooseFolder());

        importFilesButton = new Button("Import Files");
        importFilesButton.getStyleClass().add("header-button");
        importFilesButton.setOnAction(e -> chooseFiles());

        datasetLabel.getStyleClass().add("chip");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, titles, spacer, datasetLabel, importFolderButton, importFilesButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");
        return header;
    }

    private VBox buildSearchCard() {
        searchField = new TextField();
        searchField.setPromptText("Phrase or Boolean query");
        searchField.getStyleClass().add("search-field");
        searchField.setOnAction(e -> runSearch());
        HBox.setHgrow(searchField, Priority.ALWAYS);

        searchButton = new Button("Search");
        searchButton.getStyleClass().add("primary-button");
        searchButton.setDefaultButton(true);
        searchButton.setOnAction(e -> runSearch());

        clearButton = new Button("Clear");
        clearButton.getStyleClass().add("secondary-button");
        clearButton.setOnAction(e -> {
            searchField.clear();
            clearResults();
        });

        HBox row1 = new HBox(10, searchField, searchButton, clearButton);

        Label presetsLabel = new Label("Assigned queries:");
        presetsLabel.getStyleClass().add("preset-label");
        HBox row2 = new HBox(10, presetsLabel,
                preset(PHRASE_1),
                preset(PHRASE_2),
                preset(PHRASE_1 + " AND " + PHRASE_2),
                preset(PHRASE_1 + " AND NOT " + PHRASE_2));
        row2.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, row1, row2);
        card.getStyleClass().add("search-card");
        VBox.setMargin(card, new Insets(14, 16, 6, 16));
        return card;
    }

    private Hyperlink preset(String query) {
        Hyperlink link = new Hyperlink(query);
        link.getStyleClass().add("preset-link");
        link.setOnAction(e -> {
            searchField.setText(query);
            runSearch();
        });
        return link;
    }

    private HBox buildStatusBar() {
        progress.setPrefSize(18, 18);
        progress.setMaxSize(18, 18);
        progress.setVisible(false);
        statusLabel.getStyleClass().add("status-label");
        HBox bar = new HBox(10, progress, statusLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }



    private void chooseFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose the dataset folder");
        File dir = chooser.showDialog(stage);
        if (dir == null) return;

        File[] list = dir.listFiles(File::isFile);
        if (list == null || list.length == 0) {
            alert(Alert.AlertType.WARNING, "This folder has no files.");
            return;
        }
        List<File> files = Arrays.asList(list);
        loadDataset("Importing " + dir.getName() + "...",
                () -> EngineData.fromFiles(sparkConfig.createSparkSession(), files));
    }

    private void chooseFiles() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose the dataset files (any extension)");
        List<File> files = chooser.showOpenMultipleDialog(stage);
        if (files == null || files.isEmpty()) return;

        loadDataset("Importing " + files.size() + " file(s)...",
                () -> EngineData.fromFiles(sparkConfig.createSparkSession(), files));
    }

    private void loadDataset(String message, Callable<EngineData> job) {
        setBusy(true, message);

        Task<EngineData> task = new Task<>() {
            @Override
            protected EngineData call() throws Exception {
                return job.call();
            }
        };

        task.setOnSucceeded(e -> {
            data = task.getValue();
            refreshDataTabs();
            clearResults();
            updateDatasetInfo();
            setBusy(false, "Dataset loaded: " + data.docCount + " document(s).");
            tabs.getSelectionModel().select(0);
        });

        task.setOnFailed(e -> {
            setBusy(false, "Import failed.");
            Throwable ex = task.getException();
            alert(Alert.AlertType.ERROR, ex.getMessage() == null ? ex.toString() : ex.getMessage());
        });

        Thread thread = new Thread(task, "dataset-loader");
        thread.setDaemon(true);
        thread.start();
    }

    private void setBusy(boolean busy, String message) {
        progress.setVisible(busy);
        importFolderButton.setDisable(busy);
        importFilesButton.setDisable(busy);
        searchButton.setDisable(busy);
        statusLabel.setText(message);
    }

    private void updateDatasetInfo() {
        datasetLabel.setText(data.docCount + " documents loaded");

        StringBuilder msg = new StringBuilder();
        if (data.renamed) {
            msg.append("The file names are not in the d1..dN format, so the documents were named d1..dN ")
                    .append("by file-name order. See the Dataset tab for the mapping.\n\n");
        }
        if (!data.skippedFiles.isEmpty()) {
            msg.append("Skipped (not UTF-8 text files):\n")
                    .append(String.join("\n", data.skippedFiles));
        }
        if (msg.length() > 0) {
            alert(Alert.AlertType.INFORMATION, msg.toString().trim());
        }
    }

    private void alert(Alert.AlertType type, String text) {
        Alert a = new Alert(type, text);
        a.setHeaderText(null);
        a.initOwner(stage);
        a.getDialogPane().getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        a.getDialogPane().getStyleClass().add("dark-dialog");
        a.showAndWait();
    }


    private ScrollPane buildSearchPane() {
        summaryLabel = new Label();
        summaryLabel.setWrapText(true);
        summaryLabel.setMaxWidth(Double.MAX_VALUE);
        summaryLabel.getStyleClass().add("summary-label");

        phraseTable = newTable(List.of("Phrase", "Document", "Start positions", "Token ranges"), true);
        vectorTable = newTable(List.of("Term", "Weighted TF", "Query TF-IDF", "Normalized weight"), true);
        resultsTable = newTable(List.of("Rank", "Document", "Similarity"), true);
        for (TableView<String[]> t : List.of(phraseTable, vectorTable, resultsTable)) {
            t.setPrefHeight(180);
            t.setMinHeight(180);
        }

        vectorLengthLabel = new Label();
        vectorLengthLabel.getStyleClass().add("muted-label");
        rankingLabel = new Label();
        rankingLabel.setMaxWidth(Double.MAX_VALUE);
        rankingLabel.getStyleClass().add("ranking-label");

        VBox box = new VBox(16,
                summaryLabel,
                section("Phrase matches (Positional Index)", phraseTable),
                section("Query vector", vectorLengthLabel, vectorTable),
                section("Similarity scores", resultsTable, rankingLabel));
        box.setPadding(new Insets(16));
        box.getStyleClass().add("search-page");

        ScrollPane pane = new ScrollPane(box);
        pane.setFitToWidth(true);
        clearResults();
        return pane;
    }

    private VBox section(String title, Node... nodes) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        VBox box = new VBox(6);
        box.getChildren().add(label);
        box.getChildren().addAll(nodes);
        return box;
    }

    private void showRanking(boolean visible) {
        rankingLabel.setVisible(visible);
        rankingLabel.setManaged(visible);
    }

    private void clearResults() {
        summaryLabel.setText("Type a phrase or a Boolean query (AND / AND NOT) above, then press Search.");
        vectorLengthLabel.setText("");
        rankingLabel.setText("");
        showRanking(false);
        phraseTable.getItems().clear();
        vectorTable.getItems().clear();
        resultsTable.getItems().clear();
    }


    private String[] parseQuery(String raw) {
        if (raw == null) return null;
        String s = raw.replace("\"", "").replace("\u201C", "").replace("\u201D", "").trim();
        if (s.isEmpty()) return null;

        Matcher m = AND_NOT.matcher(s);
        if (m.matches()) return new String[]{m.group(1).trim(), "AND NOT", m.group(2).trim()};

        m = AND.matcher(s);
        if (m.matches()) return new String[]{m.group(1).trim(), "AND", m.group(2).trim()};

        return new String[]{s, null, ""};
    }

    private void runSearch() {
        if (data == null) {
            statusLabel.setText("Load a dataset first.");
            return;
        }
        String[] q = parseQuery(searchField.getText());
        if (q == null) {
            statusLabel.setText("Please type a query first.");
            return;
        }
        String p1 = q[0];
        String op = q[1];
        String p2 = q[2];
        if (p1.isEmpty() || (op != null && p2.isEmpty())) {
            statusLabel.setText("Both sides of the Boolean operator need a phrase.");
            return;
        }

        QueryProcessor qp = data.queryProcessor;
        List<String[]> phraseRows = new ArrayList<>();
        addPhraseRows(phraseRows, p1, qp.getPhraseMatches(p1));

        List<SearchResult> results;
        String vectorText;
        String summary;

        if (op == null) {
            results = qp.processQuery(p1);
            vectorText = p1;
            summary = "Phrase query \"" + p1 + "\"  |  matching documents: " + ids(results);
        } else {
            addPhraseRows(phraseRows, p2, qp.getPhraseMatches(p2));
            results = qp.processBooleanQuery(p1, op, p2);

            vectorText = op.equals("AND") ? p1 + " " + p2 : p1;
            summary = "Boolean query \"" + p1 + "\" " + op + " \"" + p2 + "\"  |  result: " + ids(results);
        }

        List<String> terms = tokenizer.tokenize(vectorText);
        Map<String, Double> vector = tfidfCalculator.calculateQueryTFIDF(terms, data.idf);
        Map<String, Double> normalized = normalizer.normalizeVector(vector);

        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String t : terms) counts.merge(t, 1, Integer::sum);

        List<String[]> vectorRows = new ArrayList<>();
        for (Map.Entry<String, Double> e : vector.entrySet()) {
            double weightedTf = 1 + Math.log10(counts.get(e.getKey()));
            vectorRows.add(new String[]{e.getKey(),
                    String.format(DECIMAL_FORMAT, weightedTf),
                    String.format(DECIMAL_FORMAT, e.getValue()),
                    String.format(DECIMAL_FORMAT, normalized.get(e.getKey()))});
        }

        List<String> ignored = new ArrayList<>();
        for (String t : counts.keySet()) {
            if (!data.idf.containsKey(t)) ignored.add(t);
        }

        vectorLengthLabel.setText(String.format("Query vector length = %.6f", normalizer.calculateVectorLength(vector))
                + (ignored.isEmpty() ? "" : "   (terms not in the dataset: " + String.join(", ", ignored) + ")"));


        List<String[]> resultRows = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            SearchResult r = results.get(i);
            resultRows.add(new String[]{String.valueOf(i + 1), r.getDocId(),
                    String.format(DECIMAL_FORMAT, r.getScore())});
        }

        summaryLabel.setText(summary);
        phraseTable.setItems(FXCollections.observableArrayList(phraseRows));
        vectorTable.setItems(FXCollections.observableArrayList(vectorRows));
        resultsTable.setItems(FXCollections.observableArrayList(resultRows));
        rankingLabel.setText(results.isEmpty() ? "No matching documents."
                : "Ranking (highest similarity first):  "
                  + results.stream().map(SearchResult::getDocId).collect(Collectors.joining("  >  ")));
        showRanking(true);
        statusLabel.setText(results.size() + " matching document(s).");
    }

    private void addPhraseRows(List<String[]> rows, String phrase, Map<String, List<Integer>> matches) {
        int len = tokenizer.tokenize(phrase).size();
        if (matches.isEmpty()) {
            rows.add(new String[]{phrase, "(none)", "", ""});
            return;
        }
        for (Map.Entry<String, List<Integer>> e : matches.entrySet()) {
            String starts = e.getValue().stream().map(String::valueOf).collect(Collectors.joining(", "));
            String ranges = e.getValue().stream()
                    .map(s -> s + "-" + (s + len - 1)).collect(Collectors.joining(", "));
            rows.add(new String[]{phrase, e.getKey(), starts, ranges});
        }
    }

    private String ids(List<SearchResult> results) {
        return results.isEmpty() ? "(none)"
                : results.stream().map(SearchResult::getDocId).collect(Collectors.joining(", "));
    }


    private void refreshDataTabs() {
        List<Tab> list = new ArrayList<>();
        list.add(searchTab);
        list.add(new Tab("Dataset", buildDatasetTable()));
        list.add(new Tab("Positional Index", buildIndexTable()));
        list.add(new Tab("Raw TF", matrixTable(data.tf)));
        list.add(new Tab("Weighted TF", matrixTable(data.weightedTF)));
        list.add(new Tab("DF / IDF", buildDfIdfTable()));
        list.add(new Tab("TF-IDF", matrixTable(data.tfidf)));
        list.add(new Tab("Vector Lengths", buildLengthsTable()));
        list.add(new Tab("Normalized TF-IDF", matrixTable(data.normalizedMatrix)));
        tabs.getTabs().setAll(list);
    }

    private TableView<String[]> buildDatasetTable() {
        TableView<String[]> table = newTable(List.of("Document", "File", "Words", "Text"), true);
        List<String[]> rows = new ArrayList<>();
        for (Document d : data.documents) {
            rows.add(new String[]{d.getId(), data.sources.getOrDefault(d.getId(), ""),
                    String.valueOf(tokenizer.tokenize(d.getContent()).size()),
                    d.getContent().replaceAll("\\s+", " ").trim()});
        }
        table.setItems(FXCollections.observableArrayList(rows));
        table.getColumns().get(0).setMaxWidth(90);
        table.getColumns().get(2).setMaxWidth(80);
        return table;
    }

    private TableView<String[]> buildIndexTable() {
        TableView<String[]> table = newTable(List.of("Term", "Document IDs and 1-based positions"), true);
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, Map<String, List<Integer>>> term : data.positionalIndex.getIndex().entrySet()) {
            String postings = term.getValue().entrySet().stream()
                    .map(e -> e.getKey() + ": " + e.getValue().stream()
                            .map(String::valueOf).collect(Collectors.joining(", ")))
                    .collect(Collectors.joining("; "));
            rows.add(new String[]{term.getKey(), postings});
        }
        table.setItems(FXCollections.observableArrayList(rows));
        table.getColumns().get(0).setMaxWidth(180);
        return table;
    }

    private TableView<String[]> buildDfIdfTable() {
        TableView<String[]> table = newTable(List.of("Term", "DF", "IDF = log10(N / DF)"), true);
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, Integer> e : data.df.entrySet()) {
            rows.add(new String[]{e.getKey(), String.valueOf(e.getValue()),
                    String.format(DECIMAL_FORMAT, data.idf.get(e.getKey()))});
        }
        table.setItems(FXCollections.observableArrayList(rows));
        return table;
    }

    private TableView<String[]> buildLengthsTable() {
        TableView<String[]> table = newTable(List.of("Document", "Vector length"), true);
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, Double> e : data.docLengths.entrySet()) {
            rows.add(new String[]{e.getKey(), String.format(DECIMAL_FORMAT, e.getValue())});
        }
        table.setItems(FXCollections.observableArrayList(rows));
        return table;
    }


    private TableView<String[]> matrixTable(Map<String, ? extends Map<String, ? extends Number>> matrix) {
        List<String> docIds = new ArrayList<>(data.docIds);
        List<String> headers = new ArrayList<>();
        headers.add("Term");
        headers.addAll(docIds);

        TableView<String[]> table = newTable(headers, false);
        table.getColumns().get(0).setPrefWidth(130);
        for (int i = 1; i < table.getColumns().size(); i++) {
            table.getColumns().get(i).setPrefWidth(80);
        }

        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, ? extends Map<String, ? extends Number>> entry : matrix.entrySet()) {
            String[] row = new String[docIds.size() + 1];
            row[0] = entry.getKey();
            for (int i = 0; i < docIds.size(); i++) {
                Number value = entry.getValue().get(docIds.get(i));
                row[i + 1] = (value == null || value.doubleValue() == 0.0)
                        ? "0" : String.format(DECIMAL_FORMAT, value.doubleValue());
            }
            rows.add(row);
        }
        table.setItems(FXCollections.observableArrayList(rows));
        return table;
    }

    private TableView<String[]> newTable(List<String> headers, boolean constrained) {
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(constrained
                ? TableView.CONSTRAINED_RESIZE_POLICY
                : TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No data"));
        for (int i = 0; i < headers.size(); i++) {
            final int idx = i;
            TableColumn<String[], String> column = new TableColumn<>(headers.get(i));
            column.setCellValueFactory(c -> new SimpleStringProperty(
                    idx < c.getValue().length ? c.getValue()[idx] : ""));
            table.getColumns().add(column);
        }
        return table;
    }
}