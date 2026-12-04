package edu.lab.cms.common;

public class CmsError extends RuntimeException {
    private final int status;

    public CmsError(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static void require(boolean condition, int status, String message) {
        if (!condition) {
            throw new CmsError(status, message);
        }
    }
}
