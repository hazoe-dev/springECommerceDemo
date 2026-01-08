package dev.hazoe.springecom.exception;

public class ResourceNotFoundException extends RuntimeException  {
    public ResourceNotFoundException(String msg) {
        super(msg);
    }
}
