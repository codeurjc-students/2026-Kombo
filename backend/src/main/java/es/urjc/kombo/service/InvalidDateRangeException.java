package es.urjc.kombo.service;

// A period whose first day is after the last one (400)
public class InvalidDateRangeException extends RuntimeException {

    public InvalidDateRangeException(String message) {
        super(message);
    }
}
