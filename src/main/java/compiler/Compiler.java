package compiler;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class Compiler {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: java Compiler <source file>");
            System.exit(1);
        }

        String inputFile = args[0];
        String source = new String(Files.readAllBytes(Paths.get(inputFile)));

        String className = Paths.get(inputFile).getFileName().toString();
        if (className.contains(".")) className = className.substring(0, className.lastIndexOf('.'));

        List<Token> tokens = Lexer.lex(source);
        List<Statement> statements = Parser.parse(tokens);
        byte[] bytecode = CodeGenerator.generate(className, statements);

        String outFile = className + ".class";
        FileOutputStream fos = new FileOutputStream(outFile);
        fos.write(bytecode);
        fos.close();

        System.out.println("Compiled successfully -> " + outFile);
    }
}
