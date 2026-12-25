package com.petadoption.web;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.petadoption.animal.AnimalNotFoundException;
import com.petadoption.animal.InvalidAnimalStatusTransitionException;
import com.petadoption.application.AnimalNotAvailableException;
import com.petadoption.application.DuplicateOpenApplicationException;
import com.petadoption.application.FinalizationAlreadyCompletedException;
import com.petadoption.application.HomeCheckConflictException;
import com.petadoption.application.InvalidApplicationStatusTransitionException;

/**
 * Turns request errors into RFC 9457 problem responses, so every endpoint reports them the same way.
 * Validation errors list each invalid field under "errors", for example {"name": "is required"}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail invalidBody(MethodArgumentNotValidException exception) {
		Map<String, String> errors = exception.getBindingResult().getFieldErrors().stream()
			.collect(Collectors.toMap(FieldError::getField, ApiExceptionHandler::message,
					(first, second) -> first, LinkedHashMap::new));
		String detail = errors.entrySet().stream()
			.map(error -> error.getKey() + " " + error.getValue())
			.collect(Collectors.joining("; "));

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
		problem.setTitle("Invalid request");
		problem.setProperty("errors", errors);
		return problem;
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ProblemDetail unreadableBody(HttpMessageNotReadableException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"The request body is not valid JSON, or a field has the wrong type.");
		problem.setTitle("Invalid request");
		return problem;
	}

	@ExceptionHandler(AnimalNotFoundException.class)
	ProblemDetail notFound(AnimalNotFoundException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
		problem.setTitle("Not found");
		return problem;
	}

	@ExceptionHandler({ InvalidAnimalStatusTransitionException.class,
			InvalidApplicationStatusTransitionException.class, FinalizationAlreadyCompletedException.class })
	ProblemDetail forbiddenStatusChange(RuntimeException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
		problem.setTitle("Status change not allowed");
		return problem;
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	ProblemDetail concurrentUpdate() {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"The record changed during this request. Reload it before retrying.");
		problem.setTitle("Concurrent update");
		return problem;
	}

	@ExceptionHandler({ AnimalNotAvailableException.class, DuplicateOpenApplicationException.class,
			HomeCheckConflictException.class })
	ProblemDetail applicationRefused(RuntimeException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
		problem.setTitle("Application not accepted");
		return problem;
	}

	private static String message(FieldError error) {
		return error.getDefaultMessage() == null ? "is invalid" : error.getDefaultMessage();
	}

}
