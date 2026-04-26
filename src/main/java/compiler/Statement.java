package compiler;

public class Statement {
    public enum Kind {
        DECLARE,   // INT X; or DOUBLE X;
        ASSIGN,    // X = Y; or X = Y + Z;
        INPUT,     // INPUT X;
        PRINT,     // PRINT X; or PRINT 5;
        IF_THEN    // IF X > Y THEN <stmt>
    }

    public Kind kind;

    // DECLARE
    public String declType;   // "INT" or "DOUBLE"
    public String declVar;

    // ASSIGN
    public String assignTarget;
    public String operand1;
    public String operand2;   // null if single-arg assign
    public String operator;   // null if single-arg assign

    // INPUT
    public String inputVar;

    // PRINT
    public String printOperand;

    // IF_THEN
    public String ifLeft;
    public String ifOp;
    public String ifRight;
    public Statement thenStmt;

    public static Statement declare(String type, String var) {
        Statement s = new Statement();
        s.kind = Kind.DECLARE;
        s.declType = type;
        s.declVar = var;
        return s;
    }

    public static Statement assign(String target, String op1, String operator, String op2) {
        Statement s = new Statement();
        s.kind = Kind.ASSIGN;
        s.assignTarget = target;
        s.operand1 = op1;
        s.operator = operator;
        s.operand2 = op2;
        return s;
    }

    public static Statement input(String var) {
        Statement s = new Statement();
        s.kind = Kind.INPUT;
        s.inputVar = var;
        return s;
    }

    public static Statement print(String operand) {
        Statement s = new Statement();
        s.kind = Kind.PRINT;
        s.printOperand = operand;
        return s;
    }

    public static Statement ifThen(String left, String op, String right, Statement then) {
        Statement s = new Statement();
        s.kind = Kind.IF_THEN;
        s.ifLeft = left;
        s.ifOp = op;
        s.ifRight = right;
        s.thenStmt = then;
        return s;
    }
}
