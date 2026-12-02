package edu.fizz.remixd.runtime;

import java.util.List;

/*
 * A Function is recorded as a name and list of formal parameters or arguments.
 * These are publicly available and used by a FunctionCallExpression when the
 * function call is being evaluated.
 */
public abstract class Function {

    /** Functions can have multiple names. */
    /* these are protected because accessed in RemixdFunction */
    protected List<String> functionNames;
    protected List<String> formalParameters;
    protected List<Boolean> blockParameters;
    protected boolean transparent = false;

    public String getFunctionComment() {
        return functionComment;
    }

    protected String functionComment;

    public Function(List<String> names, List<String> parameters, List<Boolean> blockParams, boolean transparent, String comment) {
        functionNames = names;
        formalParameters = parameters;
        blockParameters = blockParams;
        this.transparent = transparent;
        if (comment != null)
            functionComment = comment.replaceAll("\t", "").strip();
        else
            functionComment = "";
    }

    public Function(List<String> names, List<String> parameters, List<Boolean> blockParams) {
        functionNames = names;
        formalParameters = parameters;
        blockParameters = blockParams;
    }

    /**
     * Get the start line of the function.
     * @return -1 indicates this was a Java function
     */
    public int getStartLine() {
        return -1;
    }

    /** Returns the first function name. */
    public String getFirstName() {
        return functionNames.getFirst();
    }

    public List<String> getAllNames() {
        return functionNames;
    }

    public int numArgs() {
        return formalParameters.size();
    }

    public String getArgument(int i) {
        return formalParameters.get(i);
    }

    public boolean isTransparent() {
        return transparent;
    }

    // need to provide access to the blockParameters indicator.
    // each element corresponds to a parameter.
    // If true then the parameter was defined as a block.
    // This is useful for autocompletion.

    public String displayName(String name) {
        StringBuilder screenName = new StringBuilder();
        int param = 0;
        for (char ch : name.toCharArray()) {
            if (ch == '⫾') {
                String formal = formalParameters.get(param);
                if (formal.equals("ME"))
                    formal = "OBJECT";
                else if (formal.startsWith("#"))
                    formal = formal.substring(1);
                if (blockParameters.get(param))
                    screenName.append("[").append(formal).append("]");
                else
                    screenName.append("(").append(formal).append(")");
                param++;
            } else {
                screenName.append(ch);
            }
        }
        return screenName.toString();
    }

    // Simple function only has one comment for all different names.
    public String getDisplayNameAndComment(String name) {
        return displayName(name) + "\n" + functionComment;
    }

    // I could have called this evaluate but a Function isn't an Expression.
    // That is the role of a FunctionCallExpression.
    public abstract Object execute(Context context) throws ReturnException, InterruptedException, VarNotFoundException, FunctionNotFoundException;
}
