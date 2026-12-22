package de.conduit.articles;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;

/** Replaces Russian and Ukrainian letters with Latin ones so that slugs keep a readable title. */
final class CyrillicTransliteration {
    private static final Map<Character, String> LATIN = Map.ofEntries(
            Map.entry('а', "a"), Map.entry('б', "b"), Map.entry('в', "v"), Map.entry('г', "g"),
            Map.entry('д', "d"), Map.entry('е', "e"), Map.entry('ё', "yo"), Map.entry('ж', "zh"),
            Map.entry('з', "z"), Map.entry('и', "i"), Map.entry('й', "y"), Map.entry('к', "k"),
            Map.entry('л', "l"), Map.entry('м', "m"), Map.entry('н', "n"), Map.entry('о', "o"),
            Map.entry('п', "p"), Map.entry('р', "r"), Map.entry('с', "s"), Map.entry('т', "t"),
            Map.entry('у', "u"), Map.entry('ф', "f"), Map.entry('х', "kh"), Map.entry('ц', "ts"),
            Map.entry('ч', "ch"), Map.entry('ш', "sh"), Map.entry('щ', "shch"), Map.entry('ъ', ""),
            Map.entry('ы', "y"), Map.entry('ь', ""), Map.entry('э', "e"), Map.entry('ю', "yu"),
            Map.entry('я', "ya"), Map.entry('є', "ye"), Map.entry('і', "i"), Map.entry('ї', "yi"),
            Map.entry('ґ', "g")
    );

    private CyrillicTransliteration() {
    }

    static String toLatin(String text) {
        // NFC keeps letters such as "й" in one character, so the map can match them.
        String composed = Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(composed.length());
        for (int i = 0; i < composed.length(); i++) {
            char letter = composed.charAt(i);
            String latin = LATIN.get(letter);
            if (latin == null) {
                result.append(letter);
            } else {
                result.append(latin);
            }
        }
        return result.toString();
    }
}
