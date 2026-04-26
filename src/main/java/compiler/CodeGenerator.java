package compiler;

import org.objectweb.asm.*;
import static org.objectweb.asm.Opcodes.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CodeGenerator {

    private MethodVisitor mv;
    private Map<String, String> varTypes = new HashMap<>();
    private Map<String, Integer> varSlots = new HashMap<>();
    private int nextSlot = 1;
    private boolean needsScanner = false;
    private List<Statement> statements;

    private CodeGenerator(List<Statement> statements) {
        this.statements = statements;
        for (Statement s : statements) {
            if (s.kind == Statement.Kind.INPUT) {
                needsScanner = true;
                break;
            }
        }
    }

    public static byte[] generate(String className, List<Statement> statements) throws Exception {
        return new CodeGenerator(statements).emit(className);
    }

    private byte[] emit(String className) throws Exception {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        cw.visit(V11, ACC_PUBLIC + ACC_SUPER, className, null, "java/lang/Object", null);

        MethodVisitor init = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(RETURN);
        init.visitMaxs(1, 1);
        init.visitEnd();

        mv = cw.visitMethod(ACC_PUBLIC + ACC_STATIC, "main", "([Ljava/lang/String;)V", null, null);
        mv.visitCode();

        if (needsScanner) {
            mv.visitTypeInsn(NEW, "java/util/Scanner");
            mv.visitInsn(DUP);
            mv.visitFieldInsn(GETSTATIC, "java/lang/System", "in", "Ljava/io/InputStream;");
            mv.visitMethodInsn(INVOKESPECIAL, "java/util/Scanner", "<init>", "(Ljava/io/InputStream;)V", false);
            mv.visitVarInsn(ASTORE, 0);
        }

        for (Statement s : statements) {
            emitStatement(s);
        }

        mv.visitInsn(RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();

        cw.visitEnd();
        return cw.toByteArray();
    }

    private void emitStatement(Statement s) throws Exception {
        switch (s.kind) {
            case DECLARE:   emitDeclare(s);  break;
            case ASSIGN:    emitAssign(s);   break;
            case INPUT:     emitInput(s);    break;
            case PRINT:     emitPrint(s);    break;
            case IF_THEN:   emitIfThen(s);   break;
        }
    }

    private void emitDeclare(Statement s) {
        varTypes.put(s.declVar, s.declType);
        int slot = nextSlot;
        varSlots.put(s.declVar, slot);
        nextSlot += s.declType.equals("DOUBLE") ? 2 : 1;

        if (s.declType.equals("INT")) {
            mv.visitInsn(ICONST_0);
            mv.visitVarInsn(ISTORE, slot);
        } else {
            mv.visitInsn(DCONST_0);
            mv.visitVarInsn(DSTORE, slot);
        }
    }

    private void emitAssign(Statement s) throws Exception {
        String targetType = varTypes.get(s.assignTarget);
        if (targetType == null)
            throw new Exception("Semantic error: variable '" + s.assignTarget + "' not declared");

        if (s.operator == null) {
            pushValue(s.operand1, targetType, true);
        } else {
            String op1Type = resolveType(s.operand1);
            String op2Type = resolveType(s.operand2);
            if (!op1Type.equals(op2Type))
                throw new Exception("Semantic error: type mismatch in operation '" + s.operand1 + " " + s.operator + " " + s.operand2 + "'");
            if (!op1Type.equals(targetType))
                throw new Exception("Semantic error: cannot assign " + op1Type + " expression to " + targetType + " variable '" + s.assignTarget + "'");
            pushValue(s.operand1, op1Type, false);
            pushValue(s.operand2, op2Type, false);
            emitArith(s.operator, op1Type);
        }

        int slot = varSlots.get(s.assignTarget);
        if (targetType.equals("INT")) {
            mv.visitVarInsn(ISTORE, slot);
        } else {
            mv.visitVarInsn(DSTORE, slot);
        }
    }

    private void emitInput(Statement s) throws Exception {
        String type = varTypes.get(s.inputVar);
        if (type == null)
            throw new Exception("Semantic error: variable '" + s.inputVar + "' not declared");
        mv.visitVarInsn(ALOAD, 0);
        if (type.equals("INT")) {
            mv.visitMethodInsn(INVOKEVIRTUAL, "java/util/Scanner", "nextInt", "()I", false);
            mv.visitVarInsn(ISTORE, varSlots.get(s.inputVar));
        } else {
            mv.visitMethodInsn(INVOKEVIRTUAL, "java/util/Scanner", "nextDouble", "()D", false);
            mv.visitVarInsn(DSTORE, varSlots.get(s.inputVar));
        }
    }

    private void emitPrint(Statement s) throws Exception {
        String type = resolveType(s.printOperand);
        mv.visitFieldInsn(GETSTATIC, "java/lang/System", "out", "Ljava/io/PrintStream;");
        pushValue(s.printOperand, type, false);
        String desc = type.equals("INT") ? "(I)V" : "(D)V";
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/io/PrintStream", "println", desc, false);
    }

    private void emitIfThen(Statement s) throws Exception {
        String leftType = resolveType(s.ifLeft);
        String rightType = resolveType(s.ifRight);
        if (!leftType.equals(rightType))
            throw new Exception("Semantic error: type mismatch in IF condition");

        pushValue(s.ifLeft, leftType, false);
        pushValue(s.ifRight, rightType, false);

        Label skipLabel = new Label();

        if (leftType.equals("INT")) {
            emitIntBranch(s.ifOp, skipLabel);
        } else {
            mv.visitInsn(DCMPG);
            emitDoubleBranch(s.ifOp, skipLabel);
        }

        emitStatement(s.thenStmt);
        mv.visitLabel(skipLabel);
    }

    private void emitIntBranch(String op, Label skip) throws Exception {
        switch (op) {
            case "==": mv.visitJumpInsn(IF_ICMPNE, skip); break;
            case "!=": mv.visitJumpInsn(IF_ICMPEQ, skip); break;
            case "<":  mv.visitJumpInsn(IF_ICMPGE, skip); break;
            case ">":  mv.visitJumpInsn(IF_ICMPLE, skip); break;
            case "<=": mv.visitJumpInsn(IF_ICMPGT, skip); break;
            case ">=": mv.visitJumpInsn(IF_ICMPLT, skip); break;
            default: throw new Exception("Unknown comparator: " + op);
        }
    }

    private void emitDoubleBranch(String op, Label skip) throws Exception {
        switch (op) {
            case "==": mv.visitJumpInsn(IFNE, skip); break;
            case "!=": mv.visitJumpInsn(IFEQ, skip); break;
            case "<":  mv.visitJumpInsn(IFGE, skip); break;
            case ">":  mv.visitJumpInsn(IFLE, skip); break;
            case "<=": mv.visitJumpInsn(IFGT, skip); break;
            case ">=": mv.visitJumpInsn(IFLT, skip); break;
            default: throw new Exception("Unknown comparator: " + op);
        }
    }

    private void emitArith(String op, String type) throws Exception {
        if (type.equals("INT")) {
            switch (op) {
                case "+": mv.visitInsn(IADD); break;
                case "-": mv.visitInsn(ISUB); break;
                case "*": mv.visitInsn(IMUL); break;
                case "/": mv.visitInsn(IDIV); break;
                default: throw new Exception("Unknown operator: " + op);
            }
        } else {
            switch (op) {
                case "+": mv.visitInsn(DADD); break;
                case "-": mv.visitInsn(DSUB); break;
                case "*": mv.visitInsn(DMUL); break;
                case "/": mv.visitInsn(DDIV); break;
                default: throw new Exception("Unknown operator: " + op);
            }
        }
    }

    private void pushValue(String operand, String expectedType, boolean allowConvert) throws Exception {
        if (varTypes.containsKey(operand)) {
            String actualType = varTypes.get(operand);
            if (!allowConvert && !actualType.equals(expectedType))
                throw new Exception("Semantic error: type mismatch using variable '" + operand + "'");
            int slot = varSlots.get(operand);
            if (actualType.equals("INT")) {
                mv.visitVarInsn(ILOAD, slot);
                if (allowConvert && expectedType.equals("DOUBLE"))
                    mv.visitInsn(I2D);
            } else {
                mv.visitVarInsn(DLOAD, slot);
                if (allowConvert && expectedType.equals("INT"))
                    mv.visitInsn(D2I);
            }
        } else {
            if (operand.contains(".")) {
                if (!allowConvert && expectedType.equals("INT"))
                    throw new Exception("Semantic error: cannot use double literal '" + operand + "' where INT is expected");
                mv.visitLdcInsn(Double.parseDouble(operand));
                if (!expectedType.equals("DOUBLE") && allowConvert)
                    mv.visitInsn(D2I);
            } else {
                if (!allowConvert && expectedType.equals("DOUBLE"))
                    throw new Exception("Semantic error: cannot use int literal '" + operand + "' where DOUBLE is expected");
                mv.visitLdcInsn(Integer.parseInt(operand));
                if (!expectedType.equals("INT") && allowConvert)
                    mv.visitInsn(I2D);
            }
        }
    }

    private String resolveType(String operand) throws Exception {
        if (varTypes.containsKey(operand)) {
            return varTypes.get(operand);
        }
        if (operand.contains(".")) return "DOUBLE";
        try {
            Integer.parseInt(operand);
            return "INT";
        } catch (NumberFormatException e) {
            throw new Exception("Semantic error: unknown operand '" + operand + "'");
        }
    }
}
