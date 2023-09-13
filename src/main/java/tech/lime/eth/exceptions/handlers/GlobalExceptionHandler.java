package tech.lime.eth.exceptions.handlers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(value = Exception.class)
    public ResponseEntity<Map<String, Object>> handleAnyException(Exception e) {
        Map<String, Object> response = new HashMap<>();
        response.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        response.put("error", String.format("An internal server exception has been thrown: %s", e.getMessage()));
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
//
//    @ResponseStatus(HttpStatus.NOT_FOUND)
//    @ExceptionHandler(value = NoHandlerFoundException.class)
//    public ResponseEntity<Map<String, Object>> handleResourceNotFoundException(NoHandlerFoundException e) {
//        Map<String, Object> response = new HashMap<>();
//        response.put("status", HttpStatus.NOT_FOUND.value());
//        response.put("error", e.getMessage());
//        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
//    }
}
