package com.pucetec.events.services

import com.pucetec.events.dto.ReservationRequest
import com.pucetec.events.entities.Attendee
import com.pucetec.events.entities.Event
import com.pucetec.events.entities.Reservation
import com.pucetec.events.entities.ReservationStatus
import com.pucetec.events.exceptions.*
import com.pucetec.events.repositories.AttendeeRepository
import com.pucetec.events.repositories.EventRepository
import com.pucetec.events.repositories.ReservationRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.any
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import java.time.LocalDateTime
import java.util.*

@ExtendWith(MockitoExtension::class)
class ReservationServiceTest {

    @Mock
    private lateinit var reservationRepository: ReservationRepository

    @Mock
    private lateinit var attendeeRepository: AttendeeRepository

    @Mock
    private lateinit var eventRepository: EventRepository

    @InjectMocks
    private lateinit var reservationService: ReservationService

    @Test
    fun `getAllReservations should return list`() {
        // Arrange
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        val event = Event(1L, "Concert", "Stadium", 100, 100)
        val reservation = Reservation(1L, attendee, event, ReservationStatus.ACTIVE, LocalDateTime.now())
        `when`(reservationRepository.findAll()).thenReturn(listOf(reservation))

        // Act
        val responses = reservationService.getAllReservations()

        // Assert
        assertEquals(1, responses.size)
        assertEquals("ACTIVE", responses[0].status)
    }

    @Test
    fun `createReservation should save reservation and decrement tickets`() {
        // Arrange
        val request = ReservationRequest(1L, 1L)
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        val event = Event(1L, "Concert", "Stadium", 100, 10)
        val savedReservation = Reservation(1L, attendee, event, ReservationStatus.ACTIVE, LocalDateTime.now())

        `when`(attendeeRepository.findById(1L)).thenReturn(Optional.of(attendee))
        `when`(eventRepository.findById(1L)).thenReturn(Optional.of(event))
        `when`(reservationRepository.countByAttendeeIdAndStatus(1L, ReservationStatus.ACTIVE)).thenReturn(0L)
        `when`(reservationRepository.save(any(Reservation::class.java))).thenReturn(savedReservation)

        // Act
        val response = reservationService.createReservation(request)

        // Assert
        assertEquals(1L, response.id)
        assertEquals("ACTIVE", response.status)
        assertEquals(9, event.availableTickets)
    }

    @Test
    fun `createReservation should throw AttendeeNotFoundException if attendee missing`() {
        // Arrange
        val request = ReservationRequest(99L, 1L)
        `when`(attendeeRepository.findById(99L)).thenReturn(Optional.empty())

        // Act & Assert
        assertThrows<AttendeeNotFoundException> {
            reservationService.createReservation(request)
        }
    }

    @Test
    fun `createReservation should throw EventNotFoundException if event missing`() {
        // Arrange
        val request = ReservationRequest(1L, 99L)
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        `when`(attendeeRepository.findById(1L)).thenReturn(Optional.of(attendee))
        `when`(eventRepository.findById(99L)).thenReturn(Optional.empty())

        // Act & Assert
        assertThrows<EventNotFoundException> {
            reservationService.createReservation(request)
        }
    }

    @Test
    fun `createReservation should throw SoldOutException if 0 tickets available`() {
        // Arrange
        val request = ReservationRequest(1L, 1L)
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        val event = Event(1L, "Concert", "Stadium", 100, 0)

        `when`(attendeeRepository.findById(1L)).thenReturn(Optional.of(attendee))
        `when`(eventRepository.findById(1L)).thenReturn(Optional.of(event))

        // Act & Assert
        assertThrows<SoldOutException> {
            reservationService.createReservation(request)
        }
    }

    @Test
    fun `createReservation should throw ReservationLimitExceededException if 4 or more active`() {
        // Arrange
        val request = ReservationRequest(1L, 1L)
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        val event = Event(1L, "Concert", "Stadium", 100, 10)

        `when`(attendeeRepository.findById(1L)).thenReturn(Optional.of(attendee))
        `when`(eventRepository.findById(1L)).thenReturn(Optional.of(event))
        `when`(reservationRepository.countByAttendeeIdAndStatus(1L, ReservationStatus.ACTIVE)).thenReturn(4L)

        // Act & Assert
        assertThrows<ReservationLimitExceededException> {
            reservationService.createReservation(request)
        }
    }

    @Test
    fun `cancelReservation should update status and increment tickets`() {
        // Arrange
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        val event = Event(1L, "Concert", "Stadium", 100, 9)
        val reservation = Reservation(1L, attendee, event, ReservationStatus.ACTIVE, LocalDateTime.now())

        `when`(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation))
        `when`(reservationRepository.save(any(Reservation::class.java))).thenReturn(reservation)

        // Act
        val response = reservationService.cancelReservation(1L)

        // Assert
        assertEquals("CANCELLED", response.status)
        assertEquals(10, event.availableTickets)
    }

    @Test
    fun `cancelReservation should throw ReservationNotFoundException if missing`() {
        // Arrange
        `when`(reservationRepository.findById(99L)).thenReturn(Optional.empty())

        // Act & Assert
        assertThrows<ReservationNotFoundException> {
            reservationService.cancelReservation(99L)
        }
    }

    @Test
    fun `cancelReservation should throw ReservationAlreadyCancelledException if already cancelled`() {
        // Arrange
        val attendee = Attendee(1L, "Gabo", "gabo@test.com")
        val event = Event(1L, "Concert", "Stadium", 100, 9)
        val reservation = Reservation(1L, attendee, event, ReservationStatus.CANCELLED, LocalDateTime.now())

        `when`(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation))

        // Act & Assert
        assertThrows<ReservationAlreadyCancelledException> {
            reservationService.cancelReservation(1L)
        }
    }
}
