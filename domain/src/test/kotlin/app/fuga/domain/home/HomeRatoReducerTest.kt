package app.fuga.domain.home

import app.fuga.domain.detection.DetectionStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The active Rato in the Home notices (task 20.12; D32-N8): it comes first, it is absent by default, nothing else changes. */
class HomeRatoReducerTest {
    private val all = PermissionsState(usageAccess = true, notifications = true, batteryExemption = true, backgroundRestricted = false)

    private fun reduce(ratoActive: Boolean, d: DetectionStatus = DetectionStatus.ACTIVE, apps: Int = 1, intentions: Int = 1, pending: Boolean = false) =
        HomeStateReducer.reduce(HomeInputs(all, apps, intentions, d, pending, ratoActive))

    @Test
    fun withoutARatoNothingChanges() {
        assertEquals(listOf<HomeNotice>(HomeNotice.Detection(DetectionStatus.ACTIVE)), reduce(false))
        assertFalse(HomeNotice.RatoActive in reduce(false, apps = 0, intentions = 0, pending = true))
    }

    @Test
    fun anActiveRatoIsTheFirstNoticeAndKeepsEveryOtherNotice() {
        val out = reduce(true, d = DetectionStatus.DETECTION_STOPPED, apps = 0, intentions = 0, pending = true)
        assertEquals(HomeNotice.RatoActive, out.first())
        assertTrue(HomeNotice.ContinueSetup in out && HomeNotice.NoApps in out && HomeNotice.NoIntention in out)
        assertTrue(HomeNotice.Detection(DetectionStatus.DETECTION_STOPPED) in out)
        assertEquals(1, out.count { it == HomeNotice.RatoActive })
    }
}
