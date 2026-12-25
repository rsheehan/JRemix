package edu.fizz.remixd.runtime;

//import edu.fizz.remixd.editor.RemixEditor;

import edu.fizz.remixd.editor.RemixdPrepareRun;

import static edu.fizz.remixd.runtime.RemixdExceptionExpression.variableNotFound;

public class ConstantValueExpression implements Expression, NamedExpression {

    String constantName;
    private int lineNumber;

    public ConstantValueExpression(String name, int lineNumber) {
        constantName = name;
        this.lineNumber = lineNumber;
    }

    public String getName() { // necessary if this variable is being passed as ref param
        return constantName;
    }

    public String getLibIDName() {
        return constantName;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    @Override
    public Object evaluate(Context context) throws RemixdException{
        LibraryExpression library;
        LibraryExpression previousMatchingLibrary = null;
        Object result = null;
        /*
        The same library can appear on the stack more than once.
        e.g.
        using graphics, turtle ; because turtle also uses graphics
         */
        for (int i = context.getLibraryStack().size() - 1; i >= 0; i--) {
            Object nextResult;
            library = context.getLibraryStack().get(i);
            nextResult = library.getConstantTable().get(constantName);
            if (nextResult != null) { // not in this lib
                if (result == null) { // no previous match
                    result = nextResult;
                } else { // existing match
                    // TODO could do a better check for equality than the name
                    if (!previousMatchingLibrary.getLibName().equals(library.getLibName())) {
                        System.err.println("Warning: Constant with multiple values");
                        System.err.printf("\"%s\" in file: \"%s\" line %d%n", constantName, RemixdPrepareRun.getFileName(), lineNumber);
                    }
                }
                previousMatchingLibrary = library;
            }
        }
        if (result == null) {
            throw new RemixdException(context.getFileWindowREPL(), constantName, lineNumber, variableNotFound); // sort of
        }
        return result;
    }

    @Override
    public String toString() {
        return constantName;
    }
}
