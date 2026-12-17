package edu.fizz.remixd.runtime;

import java.util.ArrayList;
import java.util.List;

/*
This is constructed in EvalVisitor.
When it is evaluated it gets the context of the function where
the exception was generated.
 */
public class RemixdExceptionExpression implements Expression {

    /*
    Each Expression in the list is either a constant expression
    or a string value expression - they represent the exceptions
    this expression matches. They are turned into simple strings when
    this handler is evaluated.
     */
    private final List<Expression> exceptionTypes;
    private final Block exceptionBlock;

    public RemixdExceptionExpression(List<Expression> exceptionTypes, Block exceptionBlock) {
        this.exceptionTypes = exceptionTypes;
        this.exceptionBlock = exceptionBlock;
    }

    /*
    Returns an exception handler with a list of strings showing the
    expression types it matches and the block to execute
     */
    @Override
    public RemixdExceptionHandler evaluate(Context context) throws ReturnException, InterruptedException, RemixdException {
        // evaluate the expressions which give the string exception types
        ArrayList<String> exceptionNames = new ArrayList<>();
        for (Expression expression : exceptionTypes) {
            exceptionNames.add ((String) expression.evaluate(context));
        }
        return new RemixdExceptionHandler(exceptionNames, exceptionBlock);
    }
}
