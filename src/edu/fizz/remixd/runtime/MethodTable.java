package edu.fizz.remixd.runtime;

import java.util.HashMap;

public class MethodTable extends HashMap<String, Method> {

    public MethodTable() {
        super();
    }

    public MethodTable(MethodTable methodTable) {
        super(methodTable);
    }

    public void addMethod(Method method) {
        for (String name : method.getAllNames()) {
            this.put(name, method);
        }
    }

    /** Add a getter method for a field. */
    public Method createGetter(String varName, String fileName) {
        // add a getter to the method table
        MethodName methodSig = new MethodName();
        methodSig.addToName("/get");
        methodSig.setSelfRefNow();
        methodSig.addToName(varName);
        Block block = new Block();
        // the 0, 0 at the end is only because there is no file location for the function
        block.addStatement(new VarValueExpression(varName, fileName, 0, 0));
        String comment = "Get " + varName + " of the 'OBJECT'." ;
        Method method = new Method(methodSig.getAllNames(), block, methodSig.getParameters(), methodSig.getBlockParams(), 1, comment);
        addMethod(method);
        return method;
    }

    /** Add a setter method for a field. */
    public Method createSetter(String varName) {
        // add a setter to the method table
        // now words like : MY varName 'value', set MY varName to 'value'
        MethodName methodSig = new MethodName();
//        methodSig.addToName("/set");
        methodSig.setSelfRefNow();
        methodSig.addToName(varName);
//        methodSig.addToName("/to");
        methodSig.addParam("expression"); // a formal parameter
        Block block = new Block();
        block.addStatement(new SetterAssignment(varName));
        String comment = "Set " + varName + " field of the 'OBJECT'." ;
        Method method = new Method(methodSig.getAllNames(), block, methodSig.getParameters(), methodSig.getBlockParams(), 1, comment);
        addMethod(method);
        return method;
    }
}
