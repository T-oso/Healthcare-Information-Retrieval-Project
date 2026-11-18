package healthcare.models;

    public class SearchResult {
        private String docId;
        private double score;

        public SearchResult(String docId, double score) {
            this.docId = docId;
            this.score = score;
        }


            public String getDocId() {
                return docId;
            }

            public double getScore() {
                return score;
            }



    }


