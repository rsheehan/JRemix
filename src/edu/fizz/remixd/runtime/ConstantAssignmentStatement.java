package edu.fizz.remixd.runtime;

import edu.fizz.remixd.editor.RemixdPrepareRun;

import static edu.fizz.remixd.runtime.RemixdExceptionExpression.constantReassignment;

public class ConstantAssignmentStatement extends AssignmentStatement {

    LibraryExpression libraryStoredIn = null;

    public ConstantAssignmentStatement(String name, Expression expression, int lineNumber) {
        super(name, expression, lineNumber);
    }

    // When the statement is executed this is the library the constant is stored in.
    public void setLibraryStoredIn(LibraryExpression libraryStoredIn) {
        this.libraryStoredIn = libraryStoredIn;
    }

    /*
    Constants can not be reassigned. An error message is presented to let the programmer know.
     */
    @Override
    public Object evaluate(Context context) throws ReturnException, InterruptedException, RemixdException {
        Object existingValue;
        Object value;

        // calculate the value
        // Blocks get assigned as they are. They are evaluated with do.

        if (expression instanceof Block block) {
            if (block.getContext() == null) {
                block = block.copy(); // the block could be called recursively we need a copy
                block.setContext(context);
            }
            value = block;
        } else {
            value = expression.evaluate(context);
        }

        // Check constant does not already have a different value.
        // This includes other libraries currently in scope.
        LibraryExpression library;
        int i = context.getLibraryStack().size() - 1;
        do {
            library = context.getLibraryStack().get(i);
            existingValue = library.getConstantTable().get(variableName);
            i--;
        } while (existingValue == null && i >= 0);

        if (existingValue == null)
            libraryStoredIn.getConstantTable().put(variableName, value);
        else if (existingValue.equals(value))
            // already constant with this value but either not stored in this library
            // or if the same value we store it over the top - does nothing
            libraryStoredIn.getConstantTable().put(variableName, value);
        else if (libraryStoredIn.getConstantTable().get(variableName) != null) { // already exists in this library
            throw new RemixdException(context.getFileWindowREPL(), lineNumber, constantReassignment, variableName);
        } else {
            libraryStoredIn.getConstantTable().put(variableName, value);
            System.err.println("Warning: New library constant with same name");
            System.err.printf("\"%s\" in file: \"%s\" line %d%n", variableName, RemixdPrepareRun.getFileName(), lineNumber);
        }
        if (value instanceof LibraryExpression newLibrary) {
            newLibrary.setCallName(variableName);
        }
        return value;
    }
}
