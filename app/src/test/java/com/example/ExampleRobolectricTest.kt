package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CompanySettings
import com.example.data.Creditor
import com.example.data.CreditorSummary
import com.example.util.formatKg
import com.example.util.formatNepaliRupees
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ChaiKhata", appName)
    }

    @Test
    fun `company settings falls back cleanly when blank`() {
        val blank = CompanySettings(companyName = "   ", watermarkText = "")
        assertEquals("ChaiKhata", blank.effectiveCompanyName)
        assertEquals("ChaiKhata", blank.effectiveWatermarkText)

        val custom = CompanySettings(companyName = "Jyoti Tea", watermarkText = "ORIGINAL")
        assertEquals("Jyoti Tea", custom.effectiveCompanyName)
        assertEquals("ORIGINAL", custom.effectiveWatermarkText)
    }

    @Test
    fun `creditor summary and formatters calculate balance accurately`() {
        val summary = CreditorSummary(
            creditor = Creditor(id = "c1", name = "Himalayan Tea House"),
            totalAssignedKg = 50.0,
            totalBilledAmount = 42500.0,
            totalPaidAmount = 12500.0,
            lastActivityAt = null
        )
        assertEquals(30000.0, summary.balanceDue, 0.001)
        assertEquals("Rs. 30,000", formatNepaliRupees(summary.balanceDue))
        assertEquals("50 kg", formatKg(summary.totalAssignedKg))
    }
}
