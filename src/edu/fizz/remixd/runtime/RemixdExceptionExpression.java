package edu.fizz.remixd.runtime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/*
This is constructed in EvalVisitor.
When it is evaluated it gets the context of the function where
the exception was generated.
 */
public class RemixdExceptionExpression implements Expression {

    // see BuiltInFunctionsLibrary.java
    public static String exception = "Exception";
    public static String functionNotFound = "Function not found-Exception";
    public static String variableNotFound = "Variable not found-Exception";
    public static String constantReassignment = "Constant reassigned-Exception";
    public static String binaryExpression = "Binary expression failed-Exception";
    public static String referenceParameterExpression = "Bad reference-Exception";

    private static final String FILENAME = "exception file";
    private static final String LINENUMBER = "exception line";
    private static final String DATA = "exception data";
    private static final String[] EXCEPTION_DATA = {FILENAME, LINENUMBER, DATA};

    /*
    Each Expression in the list is either a constant expression
    or a string value expression - they represent the exceptions
    this expression matches. They are turned into simple strings when
    this handler is evaluated. The exceptionParams are then evaluated
    and added to the exception handler context.
     */
    private final List<Expression> exceptionTypes;
    private final List<FieldAssignmentStatement> exceptionParamAssignments;
    private final Block exceptionBlock;
    private List<String> exceptionNames;
    private Context exceptionContext;
    private String fileName;
//    private String message;
    private int lineNumber;
    private Object exceptionInfo;

    public RemixdExceptionExpression(List<Expression> exceptionTypes, List<FieldAssignmentStatement> exceptionParams, Block exceptionBlock) {
        this.exceptionTypes = exceptionTypes;
        this.exceptionParamAssignments = exceptionParams;
        this.exceptionBlock = exceptionBlock;
    }

    /*
    Returns an exception handler with a list of strings showing the
    expression types it matches and the block to execute
     */
    @Override
    public RemixdExceptionExpression evaluate(Context context) throws ReturnException, InterruptedException, RemixdException {
        // evaluate the expressions which give the string exception types
        exceptionNames = new ArrayList<>();
        for (Expression expression : exceptionTypes) {
            exceptionNames.add((String) expression.evaluate(context));
        }
        exceptionContext = new Context(context, false);
        if (exceptionParamAssignments != null) {
            for (FieldAssignmentStatement paramAssignment : exceptionParamAssignments) {
                // store the values so can be accessed in the handler
                String variableName = paramAssignment.variableName;
                if (Arrays.asList(EXCEPTION_DATA).contains(variableName))
                    System.err.printf("Warning: Exception parameter \"%s\" matches exception data.%n", variableName);
                Object paramValue = context.retrieve(variableName, false);
                exceptionContext.assign(variableName, paramValue);
            }
        }
        return this;
    }

    public boolean isExceptionHandled(Exception exception) {
        // could gather and store, fileName, message, lineNumber
        if (exception instanceof RemixdException remixdException &&
                exceptionNames.contains(remixdException.getTypeOfException())) {
            fileName = remixdException.getFileName();
//            message = remixdException.getMessage();
            lineNumber = remixdException.getLineNumber();
            exceptionInfo = remixdException.getExceptionInfo();
            return true;
        }
        return false;
    }

    public Object execute() throws RemixdException, InterruptedException, ReturnException {
        // could use stored fileName, message, lineNumber
        // add them to the context
        exceptionContext.assign(FILENAME, fileName);
//        exceptionContext.assign(MESSAGE, message);
        exceptionContext.assign(LINENUMBER, lineNumber);
        exceptionContext.assign(DATA, exceptionInfo);
        return exceptionBlock.evaluate(exceptionContext);
    }
}
