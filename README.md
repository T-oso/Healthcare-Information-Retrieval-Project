# Information Retrieval System

An Information Storage and Retrieval course project. It builds a **Positional Index** with **Apache Spark**, computes **TF / DF / IDF / TF-IDF** weights with vector normalization, and supports **phrase queries** and **Boolean queries** (`AND`, `AND NOT`) with **cosine-similarity ranking**, all through a **JavaFX** desktop GUI.

The system works on **any dataset of text documents**. The **Healthcare** dataset (10 documents) is only the **default dataset** loaded at startup, and you can replace it at any time from the GUI.

**Built with:** Java, JavaFX, Apache Spark

---

## Features

- **Positional Index** built with Spark (term → document IDs → 1-based token positions)
- **Raw TF** and **Weighted TF** (`1 + log10(TF)`) matrices
- **DF** and **IDF** (`log10(N / DF)`) for every term
- **TF-IDF** matrix
- **Document vector lengths** and **Normalized TF-IDF** matrix
- **Phrase queries** using positional information (exact, contiguous match)
- **Boolean queries:** `phrase1 AND phrase2` and `phrase1 AND NOT phrase2`
- **Similarity scores and ranking** of the matching documents
- **Any dataset:** import a whole folder or a selection of files from the GUI, and every table and query adapts to the new data
- **Console output** of results through `ResultPrinter`

---

## Calculation Conventions

| Item | Formula |
|------|---------|
| Tokenization | Lowercase, split by whitespace |
| Positions | 1-based, every token counted left to right |
| Raw TF | Number of occurrences of the term in the document |
| Weighted TF | `1 + log10(TF)` if `TF > 0`, otherwise `0` |
| DF | Number of documents containing the term |
| IDF | `log10(N / DF)`, where `N` is the number of documents in the loaded dataset |
| TF-IDF | `Weighted TF × IDF` |
| Document vector length | `sqrt(Σ tfidf²)` over the document's terms |
| Normalized TF-IDF | `TF-IDF / document vector length` |
| Query vector | Same `1 + log10(TF)` weighting × collection IDF, then L2-normalized |
| Similarity | Dot product of the normalized query vector and the normalized document vector |

---

## Project Structure

```
src/main/java/healthcare
├── Main                                   Application entry point
├── config/          SparkConfig           Creates and stops the Spark session
├── engine/          EngineData            Loads a dataset and builds the index and all matrices
├── gui/             HealthcareApp         JavaFX user interface
├── indexing/        IndexBuilder          Spark job that builds the positional index
│                    PositionalIndex       In-memory positional index
├── models/          Document              A document (ID + text)
│                    SearchResult          A matched document with its score
├── preprocessing/   DatasetLoader         Loads the default dataset
│                    Tokenizer             Lowercasing and tokenization
├── ranking/         SimilarityCalculator  Cosine similarity between query and documents
│                    DocumentRanker         Sorts matching documents by similarity
├── retrieval/       PhraseQuery           Positional phrase matching
│                    BooleanQuery          AND / AND NOT on phrase-match sets
│                    QueryProcessor         Runs queries and returns ranked results
├── utils/           Constants             Default dataset path, assigned phrases, formats
│                    ResultPrinter          Prints results to the console
└── weighting/       TFCalculator          Raw TF
                     IDFCalculator         DF and IDF
                     TFIDFCalculator       Weighted TF, TF-IDF and query vector
                     Normalizer            Vector lengths and normalization
```

---

## Datasets

### Default dataset (Healthcare)

Loaded automatically at startup: ten documents (`d1.txt` to `d10.txt`).

| Doc | Text |
|-----|------|
| d1 | patient care |
| d2 | patient safety needs careful monitoring |
| d3 | medical research improves treatment |
| d4 | medical treatment supports patient recovery |
| d5 | patient care patient safety medical research patient care |
| d6 | hospital staff provide patient care |
| d7 | clinical teams support patient recovery through treatment |
| d8 | medical research uses patient records and clinical data |
| d9 | patient monitoring patient monitoring supports care |
| d10 | health information systems improve patient safety medical records clinical services |

### Using your own dataset

Press **Import Folder** or **Import Files** in the GUI header. Rules:

- Any number of documents, with **any file extension**, as long as they are **UTF-8 text** files.
- If **all** file names are in the `d1`, `d2`, …, `dN` format (without duplicates), the names are kept.
- Otherwise the documents are renamed `d1..dN` by **natural file-name order** (`file2` before `file10`). The **Dataset** tab shows the mapping between the new IDs and the original file names.
- Files that are not readable UTF-8 text are **skipped**, and the app lists them after the import.
- `N` in the IDF formula is the number of imported documents, so all weights are recalculated for the new dataset.

---

## Getting Started

### Requirements

- Java (JDK 17 or newer recommended)
- JavaFX
- Apache Spark (included as a project dependency)
- Maven or Gradle (according to the build file in the repository)

### Run

1. Clone the repository:
   ```bash
   git clone https://github.com/T-oso/Healthcare-Information-Retrieval-Project.git
   cd Healthcare-Information-Retrieval-Project
   ```
2. Make sure the default dataset files are in the folder set by `DATASET_PATH` in `healthcare.utils.Constants`.
3. Run `healthcare.Main` from your IDE (IntelliJ), or with your build tool. The GUI opens and loads the default dataset.

---

## Using the Application

1. Type a query in the search box, or click one of the **Assigned queries** links.
2. Press **Search** (or Enter).

Supported query forms (with any phrases):

```
phrase
phrase1 AND phrase2
phrase1 AND NOT phrase2
```

The assigned queries for the default Healthcare dataset are `patient care` and `medical research`, plus their `AND` and `AND NOT` combinations.

The **Search** tab shows three tables:

- **Phrase matches:** document, start positions and token ranges
- **Query vector:** weighted TF, query TF-IDF and normalized weight per term (terms that are not in the dataset are listed as ignored)
- **Similarity scores:** rank, document and cosine similarity

The other tabs show the full intermediate data: **Dataset**, **Positional Index**, **Raw TF**, **Weighted TF**, **DF / IDF**, **TF-IDF**, **Vector Lengths** and **Normalized TF-IDF**.

---

## Reference Results (default Healthcare dataset)

### Phrase queries

| Query | Match | Start positions | Similarity | Ranking |
|-------|-------|-----------------|------------|---------|
| `patient care` | d1 | 1 | 1.0000 | d1 > d5 > d6 |
| | d5 | 1, 7 | 0.5473 | |
| | d6 | 4 | 0.2253 | |
| `medical research` | d3 | 1 | 0.4715 | d5 > d3 > d8 |
| | d5 | 5 | 0.6325 | |
| | d8 | 1 | 0.2970 | |

### Boolean queries

| Query | Result | Similarity |
|-------|--------|------------|
| `patient care AND medical research` | d5 | d5 = 0.8296 |
| `patient care AND NOT medical research` | d1, d6 | d1 = 1.0000, d6 = 0.2253 |

### Document vector lengths

| d1 | d2 | d3 | d4 | d5 | d6 | d7 | d8 | d9 | d10 |
|----|----|----|----|----|----|----|----|----|-----|
| 0.4006 | 1.6625 | 1.2796 | 1.1590 | 0.9540 | 1.7778 | 2.0093 | 2.0318 | 1.2155 | 2.4755 |

---

## How It Works

### How positional information supports phrase queries
A normal inverted index only says *which documents* contain a term. The positional index also stores *where* the term occurs. To find a phrase such as `patient care`, we take the positions of `patient` and `care` in each document and keep the documents where `care` appears at position `p + 1` for some position `p` of `patient`.

Example (default dataset): `d9` contains both words (`patient monitoring patient monitoring supports care`), but `patient` is at positions 1 and 3 and `care` is at position 6. No position of `care` is directly after a position of `patient`, so `d9` is **not** a match. The documents `d1`, `d5` and `d6` are matches.

### DF, IDF and repeated terms
DF is the number of documents that contain a term. IDF = `log10(N / DF)`, so a term in many documents gets a low IDF and a rare term gets a high IDF. For example `patient` (DF = 9) has IDF 0.0458, while `hospital` (DF = 1) has IDF 1.0. Common terms carry little information for telling documents apart.

Repeated terms raise the raw TF (`patient` appears 3 times in `d5`). Logarithmic scaling (`1 + log10(TF)`) makes the weight grow slowly, so repetition helps but does not dominate.

### TF-IDF and normalization
TF-IDF gives high weight to terms that are frequent in a document but rare in the collection. Vector normalization (dividing by the vector length) removes the effect of document length, so longer documents do not get higher scores only because they contain more terms. After normalization, the dot product of two vectors is the cosine similarity.

### Ranking with similarity scores
For each matching document, the score is the dot product of the normalized query vector and the normalized document vector. Documents are sorted from the highest score to the lowest. For `medical research`, `d5` ranks first (0.6325) because both query terms are strongly represented in a short document.

### AND vs AND NOT
- **AND** returns the **intersection** of the two phrase-match sets. `patient care AND medical research` returns `d5`, the only document that contains both phrases.
- **AND NOT** keeps documents that match the first phrase and **removes** those that match the second. `patient care AND NOT medical research` matches `{d1, d5, d6}` minus `{d3, d5, d8}`, which returns `d1` and `d6`.

For `AND` the query vector uses the terms of both phrases. For `AND NOT` it uses only the first phrase.

---

## Team

| Name | GitHub | Contribution |
|------|--------|--------------|
| Tasneem Kadry | [@T-oso](https://github.com/T-oso) | _add contribution_ |
| Jana | [@JANAaa5](https://github.com/JANAaa5) | _add contribution_ |
| Asmaa | [@Asmaa1167](https://github.com/Asmaa1167) | _add contribution_ |
| Menna Mahmoud | [@XXMennahMahmoudXX](https://github.com/XXMennahMahmoudXX) | _add contribution_ |
| Youssef Hisham | [@Youssssefhisham](https://github.com/Youssssefhisham) | _add contribution_ |
| Shaza Saad | [@shaza3578-hash](https://github.com/shaza3578-hash) | _add contribution_ |
| Lekaa | [@lekaa6](https://github.com/lekaa6) | _add contribution_ |

---

## Course

Information Storage and Retrieval, Fall 2026.