package com.ankit.rideshare.app

import com.ankit.rideshare.app.ui.screens.secondsLeft
import com.ankit.rideshare.app.ui.screens.validOtp
import org.junit.Assert.*
import org.junit.Test
import com.ankit.rideshare.app.data.*
import com.google.gson.Gson

class OtpTest {
    @Test fun sixDigitsIncludingLeadingZeroes() {
        assertTrue(validOtp("001234"))
        assertFalse(validOtp("01234"))
        assertFalse(validOtp("1234567"))
        assertFalse(validOtp("12345X"))
    }

    @Test fun loginAndRideCodesHaveSeparateFields() {
        val gson = Gson()
        val challenge = gson.fromJson(
            """{"challengeId":"c","retryAfterSeconds":300,"maskedPhone":"***234"}""",
            LoginResponse::class.java
        )
        assertEquals("c", challenge.challengeId)
        assertEquals(300, challenge.retryAfterSeconds)
        assertNull(challenge.token)
        assertEquals("""{"challengeId":"c","otp":"003456"}""", gson.toJson(VerifyLoginRequest("c", "003456")))
        assertEquals("""{"otp":"001234"}""", gson.toJson(StartRideRequest("001234")))
        assertEquals("001234", gson.fromJson("""{"startOtp":"001234"}""", Ride::class.java).startOtp)
        assertNull(gson.fromJson("""{"startOtp":null}""", Ride::class.java).startOtp)
    }

    @Test fun timerNeverEnablesResendEarly() {
        assertEquals(300L, secondsLeft(310000, 10000))
        assertEquals(1L, secondsLeft(310000, 309999))
        assertEquals(0L, secondsLeft(310000, 310000))
        assertEquals(0L, secondsLeft(310000, 320000))
    }
}
