package edu.fizz.remixd.runtime;

import java.util.List;

public class RemixdExceptionHandler implements Expression {

    // see BuiltInFunctionsLibrary.java
    public static String exception = "Exception";
    public static String functionNotFound = "Function not found-Exception";
    public static String variableNotFound = "Variable not found-Exception";
    public static String constantReassignment = "Constant reassigned-Exception";
    public static String binaryExpression = "Binary expression failed-Exception";
    public static String referenceParameterExpression = "Bad reference-Exception";
	// new user defined exceptions can be thrown by the
    // throw 'exception' function in BuiltInFunctionsLibrary.

    private final Block exceptionBlock;
    private final List<String> exceptionsHandled;

    private String fileName;
    private String message;
    private int lineNumber;

    public RemixdExceptionHandler(List<String> typeNames, Block exceptionBlock) {
        exceptionsHandled = typeNames;
        this.exceptionBlock = exceptionBlock;
    }

    public boolean isExceptionHandled(Exception exception) {
        // could gather and store, fileName, message, lineNumber
        if (exception instanceof RemixdException remixdException &&
                exceptionsHandled.contains(remixdException.getTypeOfException())) {
            fileName = remixdException.getFileName();
            message = remixdException.getMessage();
            lineNumber = remixdException.getLineNumber();
            return true;
        }
        return false;
    }

    @Override
    public Object evaluate(Context context) throws ReturnException, InterruptedException, RemixdException {
        // could use stored fileName, message, lineNumber
        // add them to the context
        context.assign("file name", fileName);
        context.assign("message", message);
        context.assign("line number", lineNumber);
        return exceptionBlock.evaluate(context);
    }
}
