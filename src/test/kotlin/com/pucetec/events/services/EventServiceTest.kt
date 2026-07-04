package com.pucetec.events.services

import com.pucetec.events.dto.EventRequest
import com.pucetec.events.entities.Event
import com.pucetec.events.exceptions.BlankFieldException
import com.pucetec.events.exceptions.EventNotFoundException
import com.pucetec.events.exceptions.InvalidCapacityException
import com.pucetec.events.repositories.EventRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.any
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import java.util.*

@ExtendWith(MockitoExtension::class)
class EventServiceTest {

    @Mock
    private lateinit var eventRepository: EventRepository

    @InjectMocks
    private lateinit var eventService: EventService

    @Test
    fun `createEvent should save event and set availableTickets to totalTickets when valid`() {
        // Arrange
        val request = EventRequest("Concert", "Stadium", 100)
        val savedEvent = Event(1L, "Concert", "Stadium", 100, 100)
        
        `when`(eventRepository.save(any(Event::class.java))).thenReturn(savedEvent)

        // Act
        val response = eventService.createEvent(request)

        // Assert
        assertEquals(1L, response.id)
        assertEquals("Concert", response.name)
        assertEquals(100, response.totalTickets)
        assertEquals(100, response.availableTickets)
    }

    @Test
    fun `createEvent should throw BlankFieldException when name is blank`() {
        // Arrange
        val request = EventRequest("", "Stadium", 100)

        // Act & Assert
        assertThrows<BlankFieldException> {
            eventService.createEvent(request)
        }
    }

    @Test
    fun `createEvent should throw BlankFieldException when venue is blank`() {
        // Arrange
        val request = EventRequest("Concert", "  ", 100)

        // Act & Assert
        assertThrows<BlankFieldException> {
            eventService.createEvent(request)
        }
    }

    @Test
    fun `createEvent should throw InvalidCapacityException when totalTickets is less than 1`() {
        // Arrange
        val request = EventRequest("Concert", "Stadium", 0)

        // Act & Assert
        assertThrows<InvalidCapacityException> {
            eventService.createEvent(request)
        }
    }

    @Test
    fun `getAllEvents should return list of events`() {
        // Arrange
        val event = Event(1L, "Concert", "Stadium", 100, 100)
        `when`(eventRepository.findAll()).thenReturn(listOf(event))

        // Act
        val responses = eventService.getAllEvents()

        // Assert
        assertEquals(1, responses.size)
        assertEquals("Concert", responses[0].name)
    }

    @Test
    fun `getEventById should return event when found`() {
        // Arrange
        val event = Event(1L, "Concert", "Stadium", 100, 100)
        `when`(eventRepository.findById(1L)).thenReturn(Optional.of(event))

        // Act
        val response = eventService.getEventById(1L)

        // Assert
        assertEquals("Concert", response.name)
    }

    @Test
    fun `getEventById should throw EventNotFoundException when not found`() {
        // Arrange
        `when`(eventRepository.findById(1L)).thenReturn(Optional.empty())

        // Act & Assert
        assertThrows<EventNotFoundException> {
            eventService.getEventById(1L)
        }
    }
}
