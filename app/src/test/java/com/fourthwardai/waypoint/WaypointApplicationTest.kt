package com.fourthwardai.waypoint

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import org.junit.Test
import org.junit.runner.RunWith
import timber.log.Timber

@RunWith(AndroidJUnit4::class)
class WaypointApplicationTest {
    @Test
    fun `app runs as WaypointApplication`() {
        assertThat(ApplicationProvider.getApplicationContext<android.app.Application>())
            .isInstanceOf(WaypointApplication::class)
    }

    @Test
    fun `debug build plants exactly one Timber tree`() {
        assertThat(Timber.treeCount).isEqualTo(if (BuildConfig.DEBUG) 1 else 0)
    }
}
