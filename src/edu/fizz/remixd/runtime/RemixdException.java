package edu.fizz.remixd.runtime;

public class RemixdException extends Exception	{

    private final String fileName;
    private final int lineNumber;
    private final String typeOfException;
    private final Object exceptionInfo;

    public RemixdException(String fileName, int lineNumber, String exceptionType, Object exceptionInfo) {
        this.fileName = fileName;
        this.lineNumber = lineNumber;
        typeOfException = exceptionType;
        this.exceptionInfo = exceptionInfo;
    }

    public String getFileName() {
        return fileName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getTypeOfException() {
        return typeOfException;
    }

    public Object getExceptionInfo() {
        return exceptionInfo;
    }
}
