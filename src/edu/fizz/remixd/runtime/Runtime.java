package edu.fizz.remixd.runtime;

import edu.fizz.remixd.editor.RemixdPrepareRun;

import java.util.HashMap;

public class Runtime {

    public static HashMap<String, LibraryExpression> loadedLibraries; // does not include base library
    // key: library code - usually a function call, value: the LibraryExpression
    /**
     * Run the program. This comes from the text in the editor.
     */
    public static Object runProgram(LibraryExpression program, String windowFile) {
        program.setCallName(windowFile); // was "Program" TODO do I get rid of this?
        program.setTrueLibrary();
        if (windowFile != null && !windowFile.equals(RemixdPrepareRun.INTERACTIVETEXT))
            RemixdPrepareRun.REPLContext = new Context(LibrariesAndCompletions.getBaseLibrary(), windowFile);
        RemixdPrepareRun.REPLContext.addLibraryToStack(program);
        loadedLibraries = new HashMap();
        Object result = RemixdNull.value();
        try {

            result = program.block.evaluate(RemixdPrepareRun.REPLContext);

        } catch (ReturnException exception) {
            System.err.println("ReturnException caught in program.");
        } catch (InterruptedException exception) {
            System.err.println("Interrupted while running program.");
        } catch (RemixdException exception) {
            System.err.printf("Error: %s%n", exception.getTypeOfException());
            System.err.printf("'%s' in file: \"%s\" ",
                              exception.getExceptionInfo(), exception.getFileName());
            int lineNumber = exception.getLineNumber();
            if (lineNumber > 0)
                System.err.printf("line: %d", lineNumber);
            System.err.println();
        } catch (RuntimeException exception) {
            // RuntimeException is super of ClassCastException
            System.err.printf("%s in running program.%n", exception);
        }
        return result;
    }

    public static void showErrorPosition(String fileName, int lineNumber, int offset) {
        System.err.format("%s - line: %d", fileName, lineNumber);
        if (offset >= 0)
            System.err.format(", offset: %d", offset);  // TODO this and next should call publish
        System.err.println();
    }

    public static void showErrorMessage(String message) {
        System.err.println(message);
    }

}
