package compiler;

import java.util.ArrayList;
import java.util.List;

public class Lexer {

    public static List<Token> lex(String input) throws Exception {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int len = input.length();

        while (i < len) {
            char c = input.charAt(i);

            if (c == ' ' || c == '\n') {
                i++;
                continue;
            }

            if (c == ';') {
                tokens.add(new Token("eos", ";"));
                i++;
                continue;
            }

            if (c == '=') {
                if (i + 1 < len && input.charAt(i + 1) == '=') {
                    tokens.add(new Token("comp", "=="));
                    i += 2;
                } else {
                    tokens.add(new Token("assn", "="));
                    i++;
                }
                continue;
            }

            if (c == '<' || c == '>' || c == '!') {
                if (i + 1 < len && input.charAt(i + 1) == '=') {
                    tokens.add(new Token("comp", "" + c + "="));
                    i += 2;
                } else if (c == '<' || c == '>') {
                    tokens.add(new Token("comp", "" + c));
                    i++;
                } else {
                    throw new Exception("Invalid token in source code: '" + c + "'");
                }
                continue;
            }

            if (c == '+' || c == '*' || c == '/') {
                tokens.add(new Token("ar", "" + c));
                i++;
                continue;
            }

            if (c == '-') {
                if (i + 1 < len && Character.isDigit(input.charAt(i + 1))) {
                    StringBuilder num = new StringBuilder("-");
                    i++;
                    while (i < len && (Character.isDigit(input.charAt(i)) || input.charAt(i) == '.')) {
                        num.append(input.charAt(i));
                        i++;
                    }
                    String numStr = num.toString();
                    if (numStr.contains(".")) {
                        tokens.add(new Token("double", numStr));
                    } else {
                        tokens.add(new Token("int", numStr));
                    }
                } else {
                    tokens.add(new Token("ar", "-"));
                    i++;
                }
                continue;
            }

            if (Character.isDigit(c)) {
                StringBuilder num = new StringBuilder();
                while (i < len && (Character.isDigit(input.charAt(i)) || input.charAt(i) == '.')) {
                    num.append(input.charAt(i));
                    i++;
                }
                if (i < len && Character.isLetter(input.charAt(i))) {
                    throw new Exception("Invalid token in source code: '" + num + input.charAt(i) + "'");
                }
                String numStr = num.toString();
                if (numStr.contains(".")) {
                    tokens.add(new Token("double", numStr));
                } else {
                    tokens.add(new Token("int", numStr));
                }
                continue;
            }

            if (Character.isLetter(c)) {
                StringBuilder word = new StringBuilder();
                while (i < len && Character.isLetterOrDigit(input.charAt(i))) {
                    word.append(input.charAt(i));
                    i++;
                }
                tokens.add(new Token("id_key", word.toString()));
                continue;
            }

            throw new Exception("Invalid token in source code: '" + c + "'");
        }

        return tokens;
    }

    public static void main(String[] args) throws Exception {
        String program =
            "INT X;\n" +
            "INT Y;\n" +
            "INT Z;\n" +
            "X = 5;\n" +
            "X = 5*X;\n" +
            "Y= 10 + 5;\n" +
            "Z= 25;\n" +
            "INPUT X;\n" +
            "IF Z >= X THEN PRINT Z;\n" +
            "IF Y>=X THEN PRINT Y;\n" +
            "PRINT 1.1115;\n";

        System.out.println("Input program:");
        System.out.println(program);
        System.out.println("Tokens:");

        List<Token> tokens = lex(program);
        System.out.println(tokens);
    }
}
