package edu.fizz.remixd.runtime;

public class StandardFunctionRedefinedException extends Exception{

    public String getFuncName() {
        return funcName;
    }

    public String getNewLibName() {
        return newLibName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    String funcName;
    String newLibName;
    int lineNumber;

    public StandardFunctionRedefinedException(String funcName, String newLibName, int lineNumber) {
        this.funcName = funcName;
        this.newLibName = newLibName;
        this.lineNumber = lineNumber;
    }
}
