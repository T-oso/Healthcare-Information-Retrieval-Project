package healthcare.retrieval;

import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;

public class BooleanQuery {

    private static TreeSet<String> newDocSet() {
        return new TreeSet<>(
                Comparator.comparingInt((String id) -> Integer.parseInt(id.substring(1))));
    }

    public Set<String> AND(Set<String> first, Set<String> second) {
        Set<String> result = newDocSet();
        result.addAll(first);
        result.retainAll(second);
        return result;
    }


    public Set<String> ANDNOT(Set<String> first, Set<String> second) {
        Set<String> result = newDocSet();
        result.addAll(first);
        result.removeAll(second);
        return result;
    }
}
