package mygit.view;

public class CommandParser {

    public String[] parse(String input) {

        String[] parts = new String[input.length() + 1];

        StringBuilder word = new StringBuilder();

        boolean inQuote = false;
        boolean started = false;

        int count = 0;

        for (int i = 0; i < input.length(); i++) {

            char ch = input.charAt(i);

            if (ch == '"') {

                inQuote = !inQuote;
                started = true;

            } else if (Character.isWhitespace(ch) && !inQuote) {

                if (started) {

                    parts[count] = word.toString();
                    count++;

                    word.setLength(0);
                    started = false;
                }

            } else {

                word.append(ch);
                started = true;
            }
        }

        if (inQuote) {
            throw new IllegalArgumentException("Unclosed quotation mark.");
        }

        if (started) {

            parts[count] = word.toString();
            count++;
        }

        String[] result = new String[count];

        for (int i = 0; i < count; i++) {
            result[i] = parts[i];
        }

        return result;
    }
}