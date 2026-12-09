package me.amirkazemzade.netwidget

import me.amirkazemzade.netwidget.data.converters.toRemained
import me.amirkazemzade.netwidget.data.models.responses.InternetPackagesSummary
import me.amirkazemzade.netwidget.data.models.responses.SubscriptionProfileData
import me.amirkazemzade.netwidget.data.models.responses.SubscriptionProfileResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionProfileConverterTest {

    @Test
    fun `maps total_internet_value and internet_percentage`() {
        val response = SubscriptionProfileResponse(
            error = false,
            data = SubscriptionProfileData(
                internetPackages = InternetPackagesSummary(
                    totalInternetValue = 11788.0,
                    internetValue = 10000.0,
                    wholeInternetValue = 20480.0,
                    internetPercentage = 57.6,
                )
            )
        )

        val remained = response.toRemained()
        assertEquals(11788L, remained.traffic.toMB())
        assertEquals(0.576f, remained.percentage, 0.0001f)
    }

    @Test
    fun `falls back to internet_value and whole_internet_value ratio`() {
        val response = SubscriptionProfileResponse(
            error = false,
            data = SubscriptionProfileData(
                internetPackages = InternetPackagesSummary(
                    totalInternetValue = null,
                    internetValue = 5120.0,
                    wholeInternetValue = 20480.0,
                    internetPercentage = null,
                )
            )
        )

        val remained = response.toRemained()
        assertEquals(5120L, remained.traffic.toMB())
        assertEquals(0.25f, remained.percentage, 0.0001f)
    }

    @Test(expected = IllegalStateException::class)
    fun `throws when internet_packages is missing`() {
        SubscriptionProfileResponse(error = false, data = SubscriptionProfileData(internetPackages = null))
            .toRemained()
    }
}
