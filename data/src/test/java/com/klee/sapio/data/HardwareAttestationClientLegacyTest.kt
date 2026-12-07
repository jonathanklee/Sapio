package com.klee.sapio.data

import android.os.Build
import com.klee.sapio.data.attestation.HardwareAttestationClient
import com.klee.sapio.domain.model.VerifiedBootState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.M])
class HardwareAttestationClientLegacyTest {

    @Test
    fun `the boot state is unknown when key attestation is not supported`() {
        assertEquals(VerifiedBootState.UNKNOWN, HardwareAttestationClient().readVerifiedBootState())
    }
}
