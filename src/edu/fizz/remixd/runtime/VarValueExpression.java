package edu.fizz.remixd.runtime;

import static edu.fizz.remixd.runtime.RemixdExceptionExpression.variableNotFound;

/** Gets the value of a variable from its name. */
public class VarValueExpression implements Expression {

    private final String fileName;
    private final String varName;
    private int lineNumber;
    private final int offSet;

    public VarValueExpression(String name, String fileName, int lineNumber, int offset) {
        varName = name;
        this.fileName = fileName;
        this.lineNumber = lineNumber;
        this.offSet = offset;
    }

    public String getName() { // necessary if this variable is being passed as ref param
        return varName;
    }

    @Override
    public Object evaluate(Context context) throws RemixdException {
        Object value;
        try {
            value = context.retrieve(varName, false);
        } catch (RemixdException _) {
            throw new RemixdException(fileName, lineNumber, variableNotFound, varName);
        }
        if (value == null)
            value = RemixdNull.value();
        return value;
    }

    @Override
    public String toString() {
        return "'" + varName + "'";
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public int getOffSet() {
        return offSet;
    }

}
