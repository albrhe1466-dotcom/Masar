package com.masar.app

import com.masar.app.data.repository.UpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("v1.0.5", "1.0.4"))
        assertTrue(UpdateChecker.isNewerVersion("1.1.0", "1.0.4"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.4", "1.0.4"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.3", "1.0.4"))
    }
}
