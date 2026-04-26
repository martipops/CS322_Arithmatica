package compiler;

import java.util.ArrayList;
import java.util.List;

public class Parser {

    private List<Token> tokens;
    private int pos;

    private Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    public static List<Statement> parse(List<Token> tokens) throws Exception {
        return new Parser(tokens).parseProgram();
    }

    private Token peek() {
        if (pos < tokens.size()) return tokens.get(pos);
        return null;
    }

    private Token consume() {
        return tokens.get(pos++);
    }

    private Token expect(String type) throws Exception {
        Token t = peek();
        if (t == null || !t.type.equals(type))
            throw new Exception("Parse error: expected " + type + " but got " + (t == null ? "end of input" : t.type + " '" + t.value + "'"));
        return consume();
    }

    private void expectEos() throws Exception {
        expect("eos");
    }

    private boolean isValue(Token t) {
        return t != null && (t.type.equals("id_key") || t.type.equals("int") || t.type.equals("double"));
    }

    private List<Statement> parseProgram() throws Exception {
        List<Statement> stmts = new ArrayList<>();
        while (pos < tokens.size()) {
            stmts.add(parseStatement());
        }
        return stmts;
    }

    private Statement parseStatement() throws Exception {
        Token t = peek();
        if (t == null) throw new Exception("Parse error: unexpected end of input");

        if (t.type.equals("id_key")) {
            switch (t.value) {
                case "INT":
                case "DOUBLE":
                    return parseDeclare();
                case "INPUT":
                    return parseInput();
                case "PRINT":
                    return parsePrint();
                case "IF":
                    return parseIfThen();
                case "THEN":
                    throw new Exception("Parse error: unexpected keyword THEN");
                default:
                    return parseAssign();
            }
        }

        throw new Exception("Invalid statement: unexpected token '" + t.value + "'");
    }

    private Statement parseDeclare() throws Exception {
        String type = consume().value;
        Token varTok = expect("id_key");
        if (varTok.value.equals("INT") || varTok.value.equals("DOUBLE") ||
            varTok.value.equals("IF") || varTok.value.equals("THEN") ||
            varTok.value.equals("INPUT") || varTok.value.equals("PRINT")) {
            throw new Exception("Parse error: expected variable name, got keyword '" + varTok.value + "'");
        }
        expectEos();
        return Statement.declare(type, varTok.value);
    }

    private Statement parseAssign() throws Exception {
        Token varTok = consume();
        expect("assn");
        Token op1 = peek();
        if (!isValue(op1)) throw new Exception("Invalid statement: expected value after '='");
        consume();

        Token next = peek();
        if (next != null && next.type.equals("ar")) {
            String operator = consume().value;
            Token op2 = peek();
            if (!isValue(op2)) throw new Exception("Invalid statement: expected value after operator");
            consume();
            expectEos();
            return Statement.assign(varTok.value, op1.value, operator, op2.value);
        }

        expectEos();
        return Statement.assign(varTok.value, op1.value, null, null);
    }

    private Statement parseInput() throws Exception {
        consume();
        Token varTok = expect("id_key");
        expectEos();
        return Statement.input(varTok.value);
    }

    private Statement parsePrint() throws Exception {
        consume();
        Token operand = peek();
        if (!isValue(operand)) throw new Exception("Invalid statement: expected value after PRINT");
        consume();
        expectEos();
        return Statement.print(operand.value);
    }

    private Statement parseIfThen() throws Exception {
        consume();
        Token left = peek();
        if (!isValue(left)) throw new Exception("Invalid IF statement: expected value after IF");
        consume();

        Token op = peek();
        if (op == null || !op.type.equals("comp"))
            throw new Exception("Invalid IF statement: expected comparator");
        consume();

        Token right = peek();
        if (!isValue(right)) throw new Exception("Invalid IF statement: expected value after comparator");
        consume();

        Token then = peek();
        if (then == null || !then.type.equals("id_key") || !then.value.equals("THEN"))
            throw new Exception("Invalid IF statement: expected THEN");
        consume();

        Statement thenStmt = parseStatement();
        return Statement.ifThen(left.value, op.value, right.value, thenStmt);
    }
}
