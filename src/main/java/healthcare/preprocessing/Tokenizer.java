package healthcare.preprocessing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class Tokenizer {

    public List<String> tokenize(String text) {

        List<String> wordsList = new ArrayList<>();

        if (text == null || text.trim().isEmpty()) {
            return wordsList;
        }

        text = text.toLowerCase(Locale.ROOT);
        text = text.replaceAll("[^a-zA-Z0-9\\s]", " ");
        text = text.trim();

        String[] words = text.split("\\s+");

        wordsList.addAll(Arrays.asList(words));

        return wordsList;
    }
}