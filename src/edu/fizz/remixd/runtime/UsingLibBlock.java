package edu.fizz.remixd.runtime;

import java.util.LinkedHashMap;
import java.util.Map;

/**
The UsingLibBlock is a statement which executes its block of statements.
It is using one or more libraries - in the libraryExpressions.

 Now changed to be a block of statements which are executed at the top-level but
 using the libraries of libraryExpressions.
 This is either at the program level or at the level of a library which this block
 defines. This determines the context for variables and constants and also where
 the functions in the usingBlock are stored.
 This has to be determined at a higher level in EvalVisitor.
 */
public class UsingLibBlock implements Expression { //extends Block {

    // The libraries which are to be added to the library stack when the block of statements is evaluated.
    private final Expression [] libExpressions;
    private final Map<Expression, LibraryExpression> librariesToUse;
    // The statements to be executed in the context of the libraries.
    private final LibraryExpression usingBlock;
    // The library this is being created inside.
    // If top-level then the program library.
    // Otherwise an explicit library.
//    private LibraryExpression libForConstants = null;

    public UsingLibBlock(Expression[] libraries, LibraryExpression functionsAndStatements) {
        libExpressions = libraries; // hold on to this for the ordering
        librariesToUse = new LinkedHashMap<>();
        for (Expression library : libraries) {
            librariesToUse.put(library, null);
        }
        usingBlock = functionsAndStatements;
    }

    public LibraryExpression getUsingBlock() {
        return usingBlock;
    }

    public Expression[] getLibraries() {
        return libExpressions;
    }

    public Map<Expression, LibraryExpression> libraryMap() {
        return librariesToUse;
    }

    public Block statements() {
        return usingBlock.block;
    }

    public static String libIdString(Expression libraryExpression) {
        if (libraryExpression instanceof NamedExpression namedExpression)
            return namedExpression.getLibIDName();
        return null;
    }

    @Override
    public Object evaluate(Context context) throws ReturnException, InterruptedException, VarNotFoundException, FunctionNotFoundException {
        LibraryExpression library;
        for (Expression libraryExpression : libExpressions) { //libraryExpressions) {
            String libID = libIdString(libraryExpression);
            library = Runtime.loadedLibraries.get(libID); // searches using the source code version of the name
            // e.g. graphics - in this case a function call
            if (library == null)
                try {
                    library = (LibraryExpression) libraryExpression.evaluate(context);
                    /*
                    It is possible the library is already loaded under another libID then we need
                    to check the remixd file to see if it is the same.
                     */
                    String remixFileName = library.getRemixFileName();
                    if (!remixFileName.isEmpty()) {
                        for (LibraryExpression loadedLibrary : Runtime.loadedLibraries.values()) {
                            if (loadedLibrary.getRemixFileName().equals(remixFileName)) { // already loaded
                                library = loadedLibrary;
                            }
                        }
                    }
                    Runtime.loadedLibraries.put(libID, library);
                } catch (ClassCastException | VarNotFoundException | FunctionNotFoundException e) {
                    System.err.printf("%s is not a library.%n", libraryExpression);
                }
            // store it so that functions which use the library
            // don't re-evaluate the library
            librariesToUse.put(libraryExpression, library);
            context.pushLibrary(library);
        }
        /*
        context libStack starts looking like:
            baseLibrary
            programLibrary
        While evaluating the block inside this usingBlock looks like
            baseLibrary
            programLibrary
            usingLib1
            usingLib2
        But the programLibrary gets any functions and constants defined in the using block.
        If inside a library definition then the libLibrary takes the place of programLibrary
         */
        context.pushLibrary(usingBlock);
        Object result = usingBlock.evaluate(context);
        context.popLibrary(); // take the using block library off again
        // before removing all using libraries
        for (int libNum = 0; libNum < libExpressions.length; libNum++) {
            context.popLibrary();
        }
        return result;
    }
}
