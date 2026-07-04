package com.pucetec.events.services

import com.pucetec.events.dto.ReservationRequest
import com.pucetec.events.dto.ReservationResponse
import com.pucetec.events.entities.Reservation
import com.pucetec.events.entities.ReservationStatus
import com.pucetec.events.exceptions.*
import com.pucetec.events.mappers.toResponse
import com.pucetec.events.repositories.AttendeeRepository
import com.pucetec.events.repositories.EventRepository
import com.pucetec.events.repositories.ReservationRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReservationService(
    private val reservationRepository: ReservationRepository,
    private val attendeeRepository: AttendeeRepository,
    private val eventRepository: EventRepository
) {

    fun getAllReservations(): List<ReservationResponse> {
        return reservationRepository.findAll().map { it.toResponse() }
    }

    @Transactional
    fun createReservation(request: ReservationRequest): ReservationResponse {
        val attendee = attendeeRepository.findById(request.attendeeId)
            .orElseThrow { AttendeeNotFoundException("Attendee with id ${request.attendeeId} not found") }

        val event = eventRepository.findById(request.eventId)
            .orElseThrow { EventNotFoundException("Event with id ${request.eventId} not found") }

        if (event.availableTickets <= 0) {
            throw SoldOutException("Event with id ${request.eventId} is sold out")
        }

        val activeReservations = reservationRepository.countByAttendeeIdAndStatus(attendee.id!!, ReservationStatus.ACTIVE)
        if (activeReservations >= 4) {
            throw ReservationLimitExceededException("Attendee with id ${request.attendeeId} cannot have more than 4 active reservations")
        }

        event.availableTickets -= 1
        eventRepository.save(event)

        val reservation = Reservation(
            attendee = attendee,
            event = event,
            status = ReservationStatus.ACTIVE
        )
        val savedReservation = reservationRepository.save(reservation)
        return savedReservation.toResponse()
    }

    @Transactional
    fun cancelReservation(reservationId: Long): ReservationResponse {
        val reservation = reservationRepository.findById(reservationId)
            .orElseThrow { ReservationNotFoundException("Reservation with id $reservationId not found") }

        if (reservation.status == ReservationStatus.CANCELLED) {
            throw ReservationAlreadyCancelledException("Reservation with id $reservationId is already cancelled")
        }

        reservation.status = ReservationStatus.CANCELLED
        
        val event = reservation.event
        event.availableTickets += 1
        eventRepository.save(event)

        val updatedReservation = reservationRepository.save(reservation)
        return updatedReservation.toResponse()
    }
}
