package com.pucetec.events.services

import com.pucetec.events.dto.AttendeeRequest
import com.pucetec.events.entities.Attendee
import com.pucetec.events.exceptions.BlankFieldException
import com.pucetec.events.repositories.AttendeeRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.any
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension

@ExtendWith(MockitoExtension::class)
class AttendeeServiceTest {

    @Mock
    private lateinit var attendeeRepository: AttendeeRepository

    @InjectMocks
    private lateinit var attendeeService: AttendeeService

    @Test
    fun `createAttendee should save and return attendee when valid`() {
        // Arrange
        val request = AttendeeRequest("Gabo", "gabo@test.com")
        val savedAttendee = Attendee(1L, "Gabo", "gabo@test.com")

        `when`(attendeeRepository.save(any(Attendee::class.java))).thenReturn(savedAttendee)

        // Act
        val response = attendeeService.createAttendee(request)

        // Assert
        assertEquals(1L, response.id)
        assertEquals("Gabo", response.name)
        assertEquals("gabo@test.com", response.email)
    }

    @Test
    fun `createAttendee should throw BlankFieldException when name is blank`() {
        // Arrange
        val request = AttendeeRequest("   ", "gabo@test.com")

        // Act & Assert
        assertThrows<BlankFieldException> {
            attendeeService.createAttendee(request)
        }
    }

    @Test
    fun `createAttendee should throw BlankFieldException when email is blank`() {
        // Arrange
        val request = AttendeeRequest("Gabo", "")

        // Act & Assert
        assertThrows<BlankFieldException> {
            attendeeService.createAttendee(request)
        }
    }
}
