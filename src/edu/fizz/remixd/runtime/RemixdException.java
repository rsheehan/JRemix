package edu.fizz.remixd.runtime;

public class RemixdException extends Exception	{

    private final String fileName;
    private final int lineNumber;
    private final String typeOfException;

    public RemixdException(String fileName, String message, int lineNumber, String exceptionType) {
        super(message);
        this.fileName = fileName;
        this.lineNumber = lineNumber;
        typeOfException = exceptionType;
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
}
