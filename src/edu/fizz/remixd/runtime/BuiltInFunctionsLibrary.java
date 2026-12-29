package edu.fizz.remixd.runtime;

import edu.fizz.remixd.EvalVisitorForEditor;
import edu.fizz.remixd.editor.RemixdApp;
import edu.fizz.remixd.editor.RemixdCompletions;
import edu.fizz.remixd.editor.RemixdPrepareRun;

import java.util.*;

import static edu.fizz.remixd.runtime.RemixdExceptionExpression.*;


public class BuiltInFunctionsLibrary extends LibraryExpression {
    public static String LINE = "\tlineNumber";

    public BuiltInFunctionsLibrary() {
        constantTable.put("EXCEPTION", exception);
        constantTable.put("FUNCTION-NOT-FOUND", functionNotFound);
        constantTable.put("VAR-NOT-FOUND", variableNotFound);
        constantTable.put("CONSTANT-REASSIGNMENT", constantReassignment);
        constantTable.put("BINARY-EXPRESSION", binaryExpression);
        constantTable.put("REFERENCE-PARAM", referenceParameterExpression);
    }

    /** A function to throw an exception. */
    public static final class ThrowFunction extends Function {
        public ThrowFunction() {
            super(
                    List.of("throw ⫾"),
                    List.of("exception"),
                    List.of(false),
                    false,
                    "Throw an exception of type 'exception'."
            );
        }

        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            String exceptionType = context.retrieve("exception", false).toString();
            int lineNumber = (int) context.retrieve(LINE, false);
            throw new RemixdException(RemixdPrepareRun.getFileName(), lineNumber, exceptionType, "User exception");
        }
    }

    /** A function to throw an exception with data. */
    public static final class ThrowWithDataFunction extends Function {
        public ThrowWithDataFunction() {
            super(
                    List.of("throw ⫾ with ⫾"),
                    List.of("exception", "exceptionInfo"),
                    List.of(false, false),
                    false,
                    "Throw an exception of type 'exception' including 'exceptionInfo'."
            );
        }

        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            String exceptionType = context.retrieve("exception", false).toString();
            Object exceptionInfo = context.retrieve("exceptionInfo", false);
            int lineNumber = (int) context.retrieve(LINE, false);
            throw new RemixdException(RemixdPrepareRun.getFileName(), lineNumber, exceptionType, exceptionInfo);
        }
    }

    /** A terminating quit function. */
    public static final class QuitFunction extends Function {
        public QuitFunction() {
            super(
                    List.of("quit ⫾"),
                    List.of("message"),
                    List.of(false),
                    false,
                    "Quit the Remixd environment showing the 'message' on the command line."
            );
        }

        public Object execute(Context context) throws RemixdException {
            String message = context.retrieve("message", false).toString();
            System.err.println(message);
            System.exit(1);
            return null;
        }
    }

    /** A debug function. */
    public static final class DebugFunction extends Function {
        public DebugFunction() {
            super(
                    List.of("debug ⫾"),
                    List.of("object"),
                    List.of(false),
                    false,
                    "Can be used to debug the Remixd environment showing the 'object' on the command line."
            );
        }

        public Object execute(Context context) throws RemixdException {
            Object object = context.retrieve("object", false);
            System.out.println(object);
            return null;
        }
    }

    /** A key code function. */
    public static final class KeyCodeFunction extends Function {
        public KeyCodeFunction() {
            super(
                    List.of("keycode of ⫾"),
                    List.of("string"),
                    List.of(false),
                    false,
                    "Return the keycode of the first character in the 'string'."
            );
        }

        public Object execute(Context context) throws RemixdException {
            String string = context.retrieve("string", false).toString();
            return (int) string.charAt(0);
        }
    }

    /** Inverse key code function. */
    public static final class CharacterFromCodeFunction extends Function {
        public CharacterFromCodeFunction() {
            super(
                    List.of("character from ⫾"),
                    List.of("keycode"),
                    List.of(false),
                    false,
                    "Return the string of the character represented by the 'keycode'."
            );
        }

        public Object execute(Context context) throws RemixdException {
            Object value = context.retrieve("keycode", false);
            int integer = ((Number)value).intValue();
            return Character.toString(integer);
        }
    }

    /** Include a Remixd source file. */
    public static final class IncludeFunction extends Function {

        public IncludeFunction() {
            super(
                    List.of("include ⫾"),
                    List.of("file-name"),
                    List.of(false),
                    false,
                    "Include the file called 'file-name'."
            );
        }
        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            String filename = context.retrieve("file-name", false).toString();
            LibraryExpression included;
            boolean completing = RemixdCompletions.isCompleting();
            try {
                // COULD HAVE EDITING INFORMATION IN THE CONTEXT
                if (completing)
                    EvalVisitorForEditor.includedLibraryStack.push(false);
                included = RemixdPrepareRun.loadPackage(filename, completing);
                if (completing)
                    EvalVisitorForEditor.includedLibraryStack.pop();
                /*
                If the package finishes with a statement which is a "library" that
                needs to be kept for evaluating with "using".
                 */
            } catch (Exception e) {
                System.err.println("Exception: " + e);
                throw(new RuntimeException("Unable to load library."));
//                return null;
            }
            /*
            The included file must now evaluate to a library.
            Everything is enveloped in libraries.
            Functions and constants are associated with the library.
            Variables (assigned to in the library block) are only useful when initializing the library.
             */
            LibraryExpression topOfStackLibrary = (LibraryExpression)context.getLibraryStack().peek();

            if (completing) {
                included.setActiveLines(topOfStackLibrary.getActiveLines());
            }

            Object result = null;
            try {
                /*
                Now with its own local context.
                This means variables assigned in the included file are not visible in the
                including program.
                 */
                Context newLibContext = new Context(LibrariesAndCompletions.getBaseLibrary(), null);
                newLibContext.addLibraryToStack(included);
                result = included.block.evaluate(newLibContext);
                if (!(result instanceof LibraryExpression) || !(((LibraryExpression) result).trueLibrary)) {
                    System.err.format("Included file \"%s\" does not evaluate to a library.%n", filename);
                    Runtime.showErrorMessage("");
                    result = null;
                } else
                    ((LibraryExpression) result).setRemixFileName(filename);
            } catch (ReturnException exception) {
                System.err.println("ReturnException caught in program.");
            }
            return result;
        }
    }

    /** Copy function. */
    public static final class CopyFunction extends Function {
        public CopyFunction() {
            super(
                List.of("copy ⫾"),
                List.of("original"),
                List.of(false),
                false,
                "Create a copy of 'original'."
            );
        }

        @Override
        public Object execute(Context context) throws RemixdException {
            Object original = context.retrieve("original", false);
            return copy(original);
        }

        public static Object copy(Object original) {
            Object copied = null;
            if (original instanceof Number)
                copied = original;
            else if (original instanceof String)
                copied = original;
            else if (original instanceof Boolean)
                copied = original;
            else if (original instanceof List<?>)
                copied = new RemixdList((List<?>)original);
            else if (original instanceof Map<?,?>)
                copied = new RemixdMap((Map<?, ?>) original);
            else if (original instanceof Iterator<?>)
                throw new RuntimeException("Can't copy Iterator");
            else if (original instanceof RemixdObject)
                copied =  ((RemixdObject)original).copy();
            else if (original instanceof Block) {
                copied = ((Block)original).copy();
            // don't need to copy range because we can reuse a range simultaneously
            }
            return copied;
        }
    }

    /** The "type of" function. Returns a string representing the type. */
    public static final class TypeOfFunction extends Function {
        public TypeOfFunction() {
            super(
                    List.of("type of ⫾"),
                    List.of("value"),
                    List.of(false),
                    false,
                    "The type of 'value'."
            );
        }

        public Object execute(Context context) throws RemixdException {
            Object value = context.retrieve("value", false);
            return getType(value);
        }
    }

    private static String getType(Object value) {
        if (value instanceof RemixdObject object) {
            String type = (String) object.getContext().variables.get("type");
            return Objects.requireNonNullElse(type, "Object");
        }
        String javaClassName = value.getClass().toString();
        int lastDotIndex = javaClassName.lastIndexOf('.');
        return javaClassName.substring(lastDotIndex + 1);
    }

    /** The "is a (type)" function. */
    public static final class IsATypeFunction extends Function {
        public IsATypeFunction() {
            super(
                    List.of("⫾ is a ⫾", "⫾ is an ⫾"),
                    List.of("value", "type-string"),
                    List.of(false, false),
                    false,
                    "Is 'value' of type 'type-string'?"
            );
        }

        @Override
        public Object execute(Context context) throws RemixdException {
            Object value = context.retrieve("value", false);
            String typeString = (String)context.retrieve("type-string", false);
            if ((value instanceof Long || value instanceof Double) && typeString.equals("number"))
                return true;
            if (value instanceof Boolean && typeString.equals("boolean"))
                return true;
            if (value instanceof String && typeString.equals("string"))
                return true;
            if (value instanceof RangeExpression && typeString.equals("range"))
                return true;
            if (value instanceof List<?> && typeString.equals("list")) // can be a range
                return true;
            if (value instanceof HashMap<?,?> && typeString.equals("map"))
                return true;
            if (value instanceof Block && typeString.equals("block"))
                return true;
            if (value instanceof RemixdObject object) {
                String type = (String) object.getContext().variables.get("type");
                if (type == null && typeString.equals("object"))
                    return true;
                else
                    return type.equals(typeString);
            }
            return false;
        }
    }

    /** The "do" function. Evaluates the block parameter. */
    public static final class DoFunction extends Function {
        public DoFunction() {
            super(
                    List.of("do ⫾"),
                    List.of("block"),
                    List.of(false),
                    true,
                    "Execute the 'block'.\n" +
                            "'block' is either a block or a statement."
            );
        }

        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            Object blockStatement = context.retrieve("block", false);
            if (blockStatement instanceof Block block) {
                return block.evaluate(context);
            } else { // a statement, it needs the context before this call
                Expression exp = (Expression)blockStatement;
                return exp.evaluate(context.parentContext);
            }
        }
    }

    public static final class DoFunctionInContext extends Function {
        public DoFunctionInContext() {
            super(
                    List.of("do ⫾ with ⫾"),
                    List.of("body", "parameter context"),
                    List.of(true, false),
                    false,
                    "Execute the 'body' in the context of 'parameter context'.\n" +
                            "'parameter context' is either a map, a list or a single value.\n" +
                            "If a map then each key is a parameter name.\n" +
                            "If a list then the 'body' must have numerical parameters starting with '1'.\n" +
                            "If a single value then it matches the parameter '1'."

            );
        }

        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException {
            Block body = null;
            RemixdMap map = null;
            try {
                body = (Block)context.retrieve("body", false);
                Object parameters = context.retrieve("parameter context", false);
                if (parameters instanceof RemixdList list) {
                    int num = 1;
                    map = new RemixdMap();
                    for (Object value : list) {
                        map.put(String.valueOf(num), value);
                        num++;
                    }
                } else if (parameters instanceof RemixdMap) {
                    map = (RemixdMap) parameters;
                } else { // we assume one variable only if not a list or map
                    map = new RemixdMap();
                    map.put("1", parameters);
                }
                // it is possible the block has a block context already
                // so the new variables need to be merged with this
                Context callContext = null;
                Context bodyContext = body.getContext();
                if (bodyContext == null) {
                    callContext = new Context(context, false);
                    callContext.variables = map;
                } else {
                    bodyContext.variables.putAll(map);
                }
                return body.evaluate(callContext);
            } catch (RemixdException e) {
                throw new RuntimeException(e);
            }
        }
    }

    /** The "input" function. Asks the user for input in the REPL.
     */
    public static final class InputFunction extends Function {
        public InputFunction() {
            super(
                    List.of("ask ⫾"),
                    List.of("question"),
                    List.of(false),
                    false,
                    "Ask the user the 'question'."
            );
        }

        public Object execute(Context context) throws RemixdException {
            String question = context.retrieve("question", false).toString();
            return RemixdApp.replPanel.inputQuestion(question);
        }
    }

    /** The "print" function. Prints the string version of the value.
     */
    public static final class PrintFunction extends Function {
        public PrintFunction() {
            super(
                    List.of("print ⫾"),
                    List.of("value"),
                    List.of(false),
                    false,
                    "Print the 'value'."
            );
        }

        public Object execute(Context context) throws RemixdException {
            Object value = context.retrieve("value", false);
            publish(value);
            return RemixdNull.value();
        }

        public static void publish(Object value) {
            if (RemixdApp.currentSwingWorker != null)
                RemixdApp.currentSwingWorker.printOutput(value.toString());
            else
                System.out.println(value);
        }
    }

    /** The standard if function. */
    public static final class IfFunction extends Function {
        public IfFunction() {
            super(
                    List.of("if ⫾ ⫾"),
                    Arrays.asList("condition", "consequence"),
                    List.of(false, true),
                    true,
                    "If 'condition' is true then execute the 'consequence'."
            );
        }

        /* The condition can be either a boolean expression or a block which returns one. */
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            Object condition = context.retrieve("condition", false);
            if (condition instanceof Block) {
                condition = ((Block)condition).evaluate(context);
            }
            if (condition instanceof Boolean bcondition && bcondition) {
                // this is when the block is evaluated
                Expression consequence = (Expression) context.retrieve("consequence", false);
                return consequence.evaluate(context);
            }
            return null;
        }
    }

    /** The equivalent of if ... else in most languages. */
    public static final class IfOtherwiseFunction extends Function {
        public IfOtherwiseFunction() {
            super(
                    List.of("if ⫾ ⫾ otherwise ⫾"),
                    Arrays.asList("condition", "consequence", "alternative"),
                    List.of(false, true, true),
                    true,
                    "If 'condition' is true execute 'consequence', otherwise execute 'alternative'."
            );
        }

        /* The condition can be either a boolean expression or a block which returns one. */
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            Object condition = context.retrieve("condition", false);
            if (condition instanceof Block) {
                condition = ((Block)condition).evaluate(context);
            }
            if (condition instanceof Boolean bcondition && bcondition) {
                // this is when the block is evaluated
                Expression consequence = (Expression) context.retrieve("consequence", false);
                return consequence.evaluate(context);
            } else {
                Expression alternative = (Expression) context.retrieve("alternative", false);
                return alternative.evaluate(context);
            }
        }
    }

    /** Return an iterator over a list or over the keys of a map, now includes strings and blocks. */
    public static final class StartFunction extends Function {

        public StartFunction() {
            super(
                    List.of("iterator from ⫾"),
                    List.of("list"),
                    List.of(false),
                    false,
                    "Create an iterator from a list, range, map, string or block."
            );
        }

        @Override
        public Iterator<?> execute(Context context) throws RemixdException {
            Iterator<?> iterator = null;
            Object listMapOrString = context.retrieve("list", false);
            if (listMapOrString instanceof SafeRemixdList safeList)
                iterator = safeList.iterator();
            else if (listMapOrString instanceof List list)
                iterator = list.iterator();
            else if (listMapOrString instanceof Map map)
                iterator = map.keySet().iterator();
            else if (listMapOrString instanceof String string) {
                iterator = new CharsList(string).iterator();
            } else if (listMapOrString instanceof Block block) {
                iterator = block.statements.iterator();
            }
            return iterator;
        }

        private static final class CharsList extends AbstractList<String> {
            String str;
            private CharsList(String string) {
                str = string;
            }

            @Override
            public String get(int index) {
                return str.substring(index, index + 1);
            }

            @Override
            public int size() {
                return str.length();
            }
        }
    }

    /** Extract the next value from the current iterator and move it on. */
    public static final class NextFunction extends Function {

        public NextFunction() {
            super(
                    List.of("next ⫾"),
                    List.of("iterator"),
                    List.of(false),
                    false,
                    "Extract the next value from the 'iterator' and move on."
            );
        }

        @Override
        public Object execute(Context context) throws RemixdException {
            Iterator<?> iterator = (Iterator<?>)context.retrieve("iterator", false);
            Object result = null;
            try {
                result = iterator.next();
            } catch (ConcurrentModificationException ex) {
                System.err.println(ex);
            }
            return result;
        }
    }

    /** Return true if the iterator has run out of elements. */
    public static final class EndFunction extends Function {

        public EndFunction() {
            super(
                    Arrays.asList("⫾ at end", "end ⫾"),
                    List.of("iterator"),
                    List.of(false),
                    false,
                    "True if 'iterator' is at the end."
            );
        }

        @Override
        public Boolean execute(Context context) throws RemixdException {
            Iterator<?> iterator = (Iterator<?>)context.retrieve("iterator", false);
            return !iterator.hasNext();
        }
    }

    /** Produces a range from start to finish. Can go backwards. */
    public static final class RangeFunction extends Function {

        public RangeFunction() {
            super(
                    List.of("⫾ to ⫾"),
                    Arrays.asList("start", "finish"),
                    List.of(false, false),
                    false,
                    "Create a range from 'start' to 'finish'.\n" +
                            "Ranges can go up or down."
            );
        }

        @Override
        public RangeExpression execute(Context context) throws RemixdException {
            long start = ((Number)context.retrieve("start", false)).longValue();
            long finish = ((Number)context.retrieve("finish", false)).longValue();
            return new RangeExpression(start, finish);
        }
    }

    /** Join two values, returning a new string. */
    public static final class ConcatFunction extends Function {

        public ConcatFunction() {
            super(
                    List.of("⫾ ⊕ ⫾", "⫾ (+) ⫾", "⫾ concatenated with ⫾"),
                    Arrays.asList("first", "second"),
                    List.of(false, false),
                    false,
                    "Concatenate 'first' and 'second' as a string."
            );
        }

        @Override
        public String execute(Context context) throws RemixdException {
            Object first = context.retrieve("first", false);
            Object second = context.retrieve("second", false);
            return first.toString() + second.toString();
        }
    }

    /** Extract a particular item from a sequence.
     * A sequence is a list, range, string or block.  */
    public static final class ExtractFunction extends Function {

        public ExtractFunction() {
            super(
                    List.of("⫾ in ⫾"),
                    Arrays.asList("index", "sequence"),
                    List.of(false, false),
                    false,
                    "Extract an item from 'sequence' at 'index'.\n" +
                            "A sequence is a list, range, string or block."
            );
        }

        @Override
        public Object execute(Context context) throws RemixdException {
            Object object = context.retrieve("sequence", false);
            int index = ((Long) context.retrieve("index", false)).intValue();
            //noinspection rawtypes
            if (object instanceof List list) { // includes SafeRemixdList and RangeExpressions
                if (index < 1 || index > list.size()) {
                    return null;
                } else {
                    return list.get(index - 1);
                }
            } else if (object instanceof String string) {
                if (index < 1 || index > string.length()) {
                    return "";
                } else {
                    return String.valueOf(string.charAt(index - 1));
                }
            } else if (object instanceof byte[] array) {
                if (index < 1 || index > array.length) {
                    return null;
                } else {
                    return (long)array[index - 1]; // converts to long
                }
            } else if(object instanceof Block block) {
                if (index < 1 || index > block.statements.size()) {
                    return null;
                } else {
                    return block.statements.get(index - 1);
                }
            }
            return null;
        }
    }

    /** Append a value onto a list or block. */
    // does not do strings or ranges, maps
    public static final class AppendFunction extends Function {

        public AppendFunction() {
            super(
                    List.of("append ⫾ to ⫾"),
                    Arrays.asList("value", "list"),
                    List.of(false, false),
                    false,
                    "Append 'value' to the end of 'list'.\n" +
                            "'list' is a list or block.\n" +
                            "If a block then 'value' must be a statement or block."
            );
        }

        @Override
        public Object execute(Context context) throws RemixdException {
            Object value = context.retrieve("value", false);
            @SuppressWarnings ("unchecked")
            Object listOrBlock = context.retrieve("list", false);
            if (listOrBlock instanceof List list) {
                list = (List<Object>) context.retrieve("list", false);
                list.add(value);
                return list;
            } else if (listOrBlock instanceof Block block) {
                block.addStatement((Expression) value);
                return block;
            }
            return null;
        }
    }

    /** Return the body of the function. */
    public static final class BodyOfFunction extends Function {

        public BodyOfFunction() {
            super(
                    List.of("body of ⫾"),
                    Arrays.asList("function block"),
                    List.of(true),
                    false,
                    "Return the body of the function which is the first statement in ['function block']."
            );
        }

        @Override
        public Object execute(Context context) throws RemixdException {
            Object value = context.retrieve("function block", false);
            if (value instanceof Block block) {
                if (!block.statements.isEmpty()) {
                    Expression expression = block.statements.getFirst();
                    if (expression instanceof FunctionCallExpression functionCall) {
                        Function function = functionCall.getFunction(context);
                        if (function instanceof RemixdFunction remixdFunction) {
                            return remixdFunction.getCodeBlock();
                        }
                    }
                }
            }
            System.err.printf("Error: in \"body of %s\". Parameter must be a block with a function call.%n", value.toString());
            return null;
        }
    }

    /** Return the length of a list, range, map, string or block. */
    public static final class LengthFunction extends Function {

        public LengthFunction() {
            super(
                    List.of("⫾ length", "length of ⫾", "end of ⫾"),
                    List.of("list"),
                    List.of(false),
                    false,
                    "Return the length of a list, range, map, string or block."
            );
        }

        @Override
        public Long execute(Context context) throws RemixdException {
            long length = 0;
            Object object = context.retrieve("list", false);
            if (object instanceof List<?> list) { // includes RangeExpressions
                length = list.size();
            } else if (object instanceof String string) {
                length = string.length();
            } else if (object instanceof Map<?,?> map) {
                length = map.size();
//            } else if (object instanceof RangeExpression range) {
//                length = range.size();
            } else if (object instanceof byte[] array) {
                length = array.length;
            } else if (object instanceof Block block) {
                length = block.statements.size();
            }
            return length;
        }
    }

    public static final class MakeSafeList extends Function {

        public MakeSafeList() {
            super(
                    List.of("safe list ⫾"),
                    List.of("list"),
                    List.of(false),
                    false,
                    "Make a safe list out of 'list'.\n" +
                            "A safe list can be modified in one thread while iterating in another."
            );
        }

        @Override
        public SafeRemixdList execute(Context context) throws RemixdException {
             RemixdList original = (RemixdList) context.retrieve("list", false);
            return new SafeRemixdList(original);
        }
    }

    public static final class RunLockBlock extends Function {

        final Object lockObject = new Object();

        public RunLockBlock() {
            super(
                    List.of("lock ⫾"),
                    List.of("block"),
                    List.of(true),
                    false,
                    "The 'block' is locked to run in a single thread at a time."
            );
        }

        @Override
        public Object execute(Context context) throws InterruptedException, ReturnException, RemixdException {
            Block blockToLock = (Block) context.retrieve("block", false);
            Object result = null;
            synchronized (lockObject) {
                result = blockToLock.evaluate(context);
            }
            return result;
        }
    }

    public static final class RandomFunction extends Function {

        public RandomFunction() {
            super(
                    List.of("random ⫾"),
                    List.of("max"),
                    List.of(false),
                    false,
                    "Produce a random value from 1 to 'max'."
            );
        }

        @Override
        public Long execute(Context context) throws RemixdException {
            long max = (Long)context.retrieve("max", false);
            return Math.round(Math.random() * (max - 1)) + 1;
        }
    }

    public static final class SquareRootFunction extends Function {
        public SquareRootFunction() {
            super(
                    List.of("sqrt ⫾", "√ ⫾"),
                    List.of("number"),
                    List.of(false),
                    false,
                    "The square root of 'number'."
            );
        }

        @Override
        public Double execute(Context context) throws RemixdException {
            double d = 0;
            Object value = context.retrieve("number", false);
            if (value instanceof Double)
                    d = (Double)value;
            else if (value instanceof Long)
                d = ((Long)value).doubleValue();
            return Math.sqrt(d);
        }

    }

    public static final class PowerFunction extends Function {
        public PowerFunction() {
            super(
                    List.of("⫾ to the power of ⫾", "⫾ ^ ⫾"),
                    List.of("number", "power"),
                    List.of(false, false),
                    false,
                    "Raise 'number' to 'power'."
            );
        }

        @Override
        public Double execute(Context context) throws RemixdException {
            double d = 0;
            double p = 0;
            Object value = context.retrieve("number", false);
            if (value instanceof Double)
                d = (Double)value;
            else if (value instanceof Long)
                d = ((Long)value).doubleValue();
            Object power = context.retrieve("power", false);
            if (power instanceof Double)
                p = (Double)power;
            else if (power instanceof Long)
                p = ((Long)power).doubleValue();
            return Math.pow(d, p);
        }
    }

    public static final class IntegerFunction extends Function {
        public IntegerFunction() {
            super(
                    List.of("truncated integer ⫾"),
                    List.of("number"),
                    List.of(false),
                    false,
                    "The truncated integer component of 'number'."
            );
        }

        @Override
        public Long execute(Context context) throws RemixdException {
            int d = 0;
            Object value = context.retrieve("number", false);
            return ((Number)value).longValue();
        }
    }

    public static final class SineFunction extends Function {
        public SineFunction() {
            super(
                    List.of("sine ⫾"),
                    List.of("number"),
                    List.of(false),
                    false,
                    "The sine of 'number'."
            );
        }

        @Override
        public Double execute(Context context) throws RemixdException {
            double d = 0;
            Object value = context.retrieve("number", false);
            if (value instanceof Double)
                d = (Double)value;
            else if (value instanceof Long)
                d = ((Long)value).doubleValue();
            return Math.sin(d);
        }
    }

    public static final class CosineFunction extends Function {
        public CosineFunction() {
            super(
                    List.of("cosine ⫾"),
                    List.of("number"),
                    List.of(false),
                    false,
                    "The cosine of 'number'."
            );
        }

        @Override
        public Double execute(Context context) throws RemixdException {
            double d = 0;
            Object value = context.retrieve("number", false);
            if (value instanceof Double)
                d = (Double)value;
            else if (value instanceof Long)
                d = ((Long)value).doubleValue();
            return Math.cos(d);
        }
    }

    public static final class ArcTangentFunction extends Function {
        public ArcTangentFunction() {
            super(
                    List.of("arc tangent ⫾ over ⫾"),
                    List.of("change-y", "change-x"),
                    List.of(false, false),
                    false,
                    "The arc tangent of 'change-y'/'change-x'."
            );
        }

        @Override
        public Double execute(Context context) throws RemixdException {
            double y = 0;
            double x = 0;
            Object value = context.retrieve("change-y", false);
            if (value instanceof Double)
                y = (Double)value;
            else if (value instanceof Long)
                y = ((Long)value).doubleValue();
            value = context.retrieve("change-x", false);
            if (value instanceof Double)
                x = (Double)value;
            else if (value instanceof Long)
                x = ((Long)value).doubleValue();
            return Math.atan2(y, x);
        }
    }

    public static final class PauseFunction extends Function {

        public PauseFunction() {
            super(
                    List.of("pause ⫾ seconds", "pause ⫾ second"),
                    List.of("time"),
                    List.of(false),
                    false,
                    "Pause for 'time' seconds."
            );
        }

        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            double seconds = ((Number) context.retrieve("time", false)).doubleValue();
            Thread.sleep((int)(seconds * 1000));
            return null;
        }
    }

    public static final class ClearFunction extends Function {

        public ClearFunction() {
            super(
                    List.of("clear"),
                    Collections.emptyList(),
                    Collections.emptyList(),
                    false,
                    "Clear the REPL window."
            );
        }

        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException {
            RemixdApp.replPanel.removeExistingTextAreas();
            RemixdApp.replPanel.addREPLTextArea();
            return "";
        }
    }

    public static final class DirectoryFunction extends Function {

        public DirectoryFunction() {
            super(
                    List.of("current directory"),
                    Collections.emptyList(),
                    Collections.emptyList(),
                    false,
                    "Returns the unchangeable current directory"
            );
        }

        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException {
            return System.getProperty("user.dir");
        }
    }

    public static final class HelpHelp extends Function {

        public HelpHelp() {
            super(
                    List.of("help", "?"),
                    Collections.emptyList(),
                    Collections.emptyList(),
                    false,
                    "Provide information about the help function."
            );
        }

        public Object execute(Context context) throws ReturnException, InterruptedException {
            return """
                    help "term"
                    \tsearches for functions which match string "term".
                    \te.g. help "for each"
                    
                    help REPL - some help for the Read Evaluate Print Loop.
                    
                    help CONSTANTS or help CONS - shows all constants at this level.
                    
                    help VARIABLES or help VARS - shows all variables at this level.
                    
                    help LIBRARIES or help LIBS - shows all libraries at this level.
                    
                    help 'variableName' or help CONSTANT-NAME - shows all methods for the object.
                    """;
        }
    }

    public static final class HelpFunction extends Function {

        public HelpFunction() {
            super(
                    List.of("help ⫾", "? ⫾"),
                    List.of("what"),
                    List.of(false),
                    false,
                    "Give help about 'what'. 'what' is normally a string.\n" +
                            "Also\n" +
                            "   help REPL\n" +
                            "   help CONSTANTS\n" +
                            "   help VARIABLES\n" +
                            "   help LIBRARIES\n" +
                            "   help 'variableName'\n" +
                            "   help CONSTANT-NAME"
            );
        }

        // TODO: add some of the keywords too
        @Override
        public Object execute(Context context) throws ReturnException, InterruptedException, RemixdException {
            Object what = context.retrieve("what", false);
            StringBuilder helpSB = new StringBuilder();
            if (what instanceof String whatString) {
                switch (whatString) {
                    case "REPL" -> helpSB.append("""
                                                         REPL Help
                                                           The REPL window is made up of multiple panels.
                                                           The panels alternate between code panels and output panels.
                                                         
                                                           You run code in the bottom code panel by Command/Control-return.
                                                           If you type into other code panels, the code is copied to the bottom panel.
                                                         
                                                         Completions
                                                           Completions can be shown for functions, 'variables' and CONSTANTS.
                                                           To see possible completions type shift-TAB after some characters.
                                                           To see completions from a library use "using". e.g.
                                                         
                                                           using graphics
                                                               window <- type shift-TAB
                                                         
                                                         Also try the help command.
                                                         
                                                           help
                                                         
                                                         or in a library e.g.
                                                         
                                                           using graphics
                                                               help "window"
                                                         """);
                    case "CONSTANTS" -> {
                        dealWithConstants(context.parentContext, helpSB);
                        int length = helpSB.length();
                        if (length > 0) // remove last '\n'
                            helpSB.delete(length - 1, length);
                    }
                    case "VARIABLES" -> dealWithVariables(context.parentContext, helpSB);
                    case "LIBRARIES" -> dealWithLibraries(context.parentContext, helpSB);
                    default -> {
                        boolean firstLine = dealWithFunctions(context.parentContext, whatString, helpSB);
                        dealWithMethods(context.parentContext, whatString, helpSB, firstLine);
                    }
                }
            } else if (what instanceof RemixdObject whatObject) {
                showAllMethods(whatObject, helpSB);
            }
            if (helpSB.isEmpty()) {
                if (what.equals("VARIABLES"))
                    helpSB.append("No variables in REPL.");
                else
                    helpSB.append("No help for ").append(what);
            }
            return helpSB.toString();
        }

        private static void dealWithLibraries(Context context, StringBuilder helpSB) {
            for (LibraryExpression library : context.getLibraryStack()) {
                String libName = library.getLibName();
                helpSB.append(libName)
                        .append('\n');
            }
        }

        private static void dealWithVariables(Context context, StringBuilder helpSB) {
            for (String name : context.variables.keySet()) {
                Object value = context.variables.get(name);
                String type = getType(value);
                helpSB.append('\'')
                        .append(name)
                        .append("' : ")
                        .append(type)
                        .append('\n');
            }
        }

        private static void dealWithConstants(Context context, StringBuilder helpSB) {
            for (LibraryExpression lib : context.getLibraryStack()) {
                helpSB.append(lib.getLibUnderlinedName()).append('\n');
                TreeMap<String, Object> constants = new TreeMap<>(lib.getConstantTable());
                // Iterate over the sorted map
                for (Map.Entry<String, Object> entry : constants.entrySet()) {
                    Object value = entry.getValue();
                    if (value instanceof String) {
                        value = "\"" + value + "\"";
                    }
                    helpSB.append(entry.getKey())
                            .append(": ")
                            .append(value)
                            .append("\n");
                }
            }
        }

        private void showAllMethods(RemixdObject whatObject, StringBuilder helpSB) {
            List<String> methodNames = new ArrayList<>();
            boolean firstMethod = true;
            for (Method method : whatObject.methodTable.values()) {
                boolean already = false;
                for (String methodName : method.getAllNames()) {
                    String name = method.displayName(methodName);
                    if (methodNames.contains(name)) {
                        already = true;
                        break;
                    } else {
                        methodNames.add(name);
                    }
                    if (!firstMethod) {
                        helpSB.append('\n');
                    } else
                        firstMethod = false;
                    helpSB.append("Method: ")
                            .append(name);
                }
                if (!already)
                    addFunctionComment(method, helpSB);
            }
        }

        /**
         * Use the context variable and constant objects and to find possible methods
         * this is better because it only gives runnable methods.
         */
        private static void dealWithMethods(Context context, String what, StringBuilder helpSB, boolean firstLine) {
            List<String> methodNames = new ArrayList<>();
            List varAndConsValues = new ArrayList(context.variables.values());
            for (LibraryExpression lib : context.getLibraryStack()) {
                TreeMap<String, Object> constants = new TreeMap<>(lib.getConstantTable());
                varAndConsValues.addAll(constants.values());
            }
            for (Object value : varAndConsValues) {
                boolean already = false;
                if (value instanceof RemixdObject object) {
                    for (Method method : object.methodTable().values()) {
                        boolean found = false;
                        boolean foundInComment = method.functionComment.contains(what);
                        for (String funcName : method.getAllNames()) {
                            if (funcName.contains(what) || foundInComment) {
                                found = true;
                                String name = method.displayName(funcName);
                                if (methodNames.contains(name)) {
                                    already = true;
                                    break;
                                } else {
                                    methodNames.add(name);
                                }
                                firstLine = isFirstLine(helpSB, firstLine);
                                helpSB.append("Method: ")
                                        .append(name);
                            }
                        }
                        if (!already && (found || foundInComment)) {
                            addFunctionComment(method, helpSB);
                        }
                    }
                }
            }
        }


        /**
         * Goes through the functions searching for ones which match "what"
         * in both the function name and the comment.
         */
        private static boolean dealWithFunctions(Context context, String what, StringBuilder helpSB) {
            Stack<LibraryExpression> libStack = context.cloneLibraryStack();
            List<Function> matchedFunctions = new ArrayList<>();
            List<Function> foundInCommentOnly = new ArrayList<>();
            boolean foundInComment;
            boolean firstLine = true;
            for (LibraryExpression lib : libStack) {
                for (Function function : lib.getFunctionTable().values()) {
                    if (matchedFunctions.contains(function))
                        continue;
                    boolean found = false;
                    foundInComment = function.functionComment.contains(what);

                    for (String funcName : function.getAllNames()) {
                        if (funcName.contains(what)) {
                            found = true;
                            break;
                        }
                    }
                    if (found) {
                        // add all names here
                        for (String funcName : function.getAllNames()) {
                            firstLine = isFirstLine(helpSB, firstLine);
                            displayFunctionName(function, funcName, helpSB);
                        }
                        addFunctionComment(function, helpSB);
                        matchedFunctions.add(function);
                    } else {
                        if (foundInComment && !foundInCommentOnly.contains(function))
                            foundInCommentOnly.add(function);
                    }
                }
            }
            for (Function commentMatchFunction : foundInCommentOnly) {
                for (String funcName : commentMatchFunction.getAllNames()) {
                    firstLine = isFirstLine(helpSB, firstLine);
                    displayFunctionName(commentMatchFunction, funcName, helpSB);
                }
                addFunctionComment(commentMatchFunction, helpSB);
            }
            return firstLine;
        }

        private static boolean isFirstLine(StringBuilder helpSB, boolean firstLine) {
            if (firstLine)
                firstLine = false;
            else
                helpSB.append("\n");
            return firstLine;
        }

        private static void displayFunctionName(Function function, String funcName, StringBuilder helpSB) {
            String name = function.displayName(funcName);
            helpSB.append("Function: ")
                    .append(name);
        }

        private static void addFunctionComment(Function function, StringBuilder helpSB) {
            if (!function.functionComment.isEmpty()) {
                StringBuilder commentBuilder = new StringBuilder("\n\t");
                commentBuilder.append(function.functionComment);
                String tabbedComment = tabbedComment(commentBuilder);
                helpSB.append(tabbedComment).append("\n");
            } else {
                helpSB.append("\n");
            }
        }

        private static String tabbedComment(StringBuilder commentBuilder) {
            int i = commentBuilder.indexOf( "\n", 2);
            while (i != -1) {
                commentBuilder.replace(i, ++i, "\n\t");
                ++i;
                i = commentBuilder.indexOf( "\n", i);
            }
            return commentBuilder.toString();
        }

    }
}