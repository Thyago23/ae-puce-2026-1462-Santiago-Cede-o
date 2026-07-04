package com.pucetec.events.exceptions

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

data class ExceptionResponse(val message: String?, val source: String = "events")

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(BlankFieldException::class, InvalidCapacityException::class)
    fun handleBadRequest(ex: RuntimeException): ResponseEntity<ExceptionResponse> {
        return ResponseEntity(ExceptionResponse(ex.message), HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(AttendeeNotFoundException::class, EventNotFoundException::class, ReservationNotFoundException::class)
    fun handleNotFound(ex: RuntimeException): ResponseEntity<ExceptionResponse> {
        return ResponseEntity(ExceptionResponse(ex.message), HttpStatus.NOT_FOUND)
    }

    @ExceptionHandler(SoldOutException::class, ReservationLimitExceededException::class, ReservationAlreadyCancelledException::class)
    fun handleConflict(ex: RuntimeException): ResponseEntity<ExceptionResponse> {
        return ResponseEntity(ExceptionResponse(ex.message), HttpStatus.CONFLICT)
    }
}
