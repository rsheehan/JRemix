package edu.fizz.remixd.runtime;

import java.util.Map;

/**
 * A RemixdFunction which is defined inside a "usingStatement".
 * It includes the expressions representing libraries which need to be evaluated only
 * the first time the function itself is called.
 */
public class FunctionInUsing extends RemixdFunction {
    // the following LibraryExpression values will have been filled in
    // by the evaluate method of UsingLibBlock before this object's
    // evaluate method is called.
    Map<Expression, LibraryExpression> librariesToUse;

    public FunctionInUsing(RemixdFunction function, Map<Expression, LibraryExpression> librariesToUse) {
        super(function.functionNames, function.codeBlock, function.formalParameters, function.blockParameters, function.transparent, function.functionComment);
        this.librariesToUse = librariesToUse;
        this.startLine = function.startLine;
        this.finishLine = function.finishLine;
    }

    // Unfortunately in order to maintain out of order execution of functions
    // we need to check if the expression has been turned into a library.
    // Now cached when evaluating UsingLibBlock, so don't add more than once.
    public Object execute(Context context) throws ReturnException, InterruptedException, VarNotFoundException, FunctionNotFoundException {
        for (Map.Entry<Expression, LibraryExpression> entry : librariesToUse.entrySet()) {

            // NEED TO CHECK IF THE LIBRARIES BEING PUSHED ARE ALREADY ON THE LIBSTACK.
            // COULD HAPPEN WHEN A USING LIB FUNCTION CALLS ANOTHER USING LIB FUNCTION

            Expression libraryExp = entry.getKey();
            LibraryExpression library = entry.getValue();
            // need to check if the library has been evaluated
            // due to double using blocks being out of order
            if (library == null) {
                library = (LibraryExpression) libraryExp.evaluate(context.parentContext);
                if (library == null) {
                    System.err.printf("Library %s not created yet.%n", libraryExp);
                    return null;
                }
                String libID = UsingLibBlock.libIdString(libraryExp);
                Runtime.loadedLibraries.put(libID, library); // so when the lib block is called we don't get the same
                // error from both calling a function in using block and executing statements in the using block
                librariesToUse.put(libraryExp, library);
            }
            context.pushLibrary(library);
        }
        Object result = codeBlock.evaluate(context);
        for (int libNum = 0; libNum < librariesToUse.size(); libNum++) {
            context.popLibrary();
        }
        return result;
    }
}
