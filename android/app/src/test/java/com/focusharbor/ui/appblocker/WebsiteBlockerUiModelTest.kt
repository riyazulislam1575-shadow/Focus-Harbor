package com.focusharbor.ui.appblocker

import com.focusharbor.data.db.entity.BlockedWebsiteEntity
import com.focusharbor.data.repository.BlockedWebsiteRepository
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.service.accessibility.RedirectUrlValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteBlockerUiModelTest {

    @Test
    fun buildWebsiteListMapsEntitiesPreservingOrder() {
        val entities = listOf(
            BlockedWebsiteEntity(id = 1L, domainOrUrlPattern = "reddit.com", createdAt = 1000L),
            BlockedWebsiteEntity(id = 2L, domainOrUrlPattern = "twitter.com", createdAt = 2000L),
        )

        val result = WebsiteBlockerUiBuilder.buildWebsiteList(entities)

        assertEquals(2, result.size)
        assertEquals(WebsiteItemUi(id = 1L, domain = "reddit.com"), result[0])
        assertEquals(WebsiteItemUi(id = 2L, domain = "twitter.com"), result[1])
    }

    @Test
    fun resolveAdultContentDnsBadgeReflectsPrivateDnsStatus() {
        val dnsOnEnv = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST,
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = true,
            ignoringBatteryOptimizations = true,
            usageAccessGranted = true,
            dnsSettingIntact = true,
        )
        val dnsOffEnv = dnsOnEnv.copy(
            privateDnsActive = false,
            privateDnsHostname = null,
            dnsSettingIntact = false,
        )

        assertEquals(
            AdultContentDnsBadge.DNS_ON,
            WebsiteBlockerUiBuilder.resolveAdultContentDnsBadge(dnsOnEnv),
        )
        assertEquals(
            AdultContentDnsBadge.DNS_OFF,
            WebsiteBlockerUiBuilder.resolveAdultContentDnsBadge(dnsOffEnv),
        )
    }

    @Test
    fun validateDomainInputNormalizesAndRejectsInvalidInputs() {
        assertNull(WebsiteBlockerUiBuilder.validateDomainInput("example.com"))
        assertNull(WebsiteBlockerUiBuilder.validateDomainInput("https://Reddit.COM/r/focus"))
        assertNull(WebsiteBlockerUiBuilder.validateDomainInput("  sub.domain.org  "))

        assertEquals(
            BlockedWebsiteRepository.INVALID_DOMAIN_ERROR,
            WebsiteBlockerUiBuilder.validateDomainInput(""),
        )
        assertEquals(
            BlockedWebsiteRepository.INVALID_DOMAIN_ERROR,
            WebsiteBlockerUiBuilder.validateDomainInput("localhost"),
        )
        assertEquals(
            BlockedWebsiteRepository.INVALID_DOMAIN_ERROR,
            WebsiteBlockerUiBuilder.validateDomainInput("invalid domain"),
        )
        assertEquals(
            BlockedWebsiteRepository.INVALID_DOMAIN_ERROR,
            WebsiteBlockerUiBuilder.validateDomainInput("example..com"),
        )
    }

    @Test
    fun validateRedirectUrlInputAcceptsHttpHttpsAndRejectsMalformed() {
        val valid = WebsiteBlockerUiBuilder.validateRedirectUrlInput("  https://www.hadithbd.com/  ")
        assertTrue(valid is RedirectUrlValidation.Valid)
        assertEquals(
            "https://www.hadithbd.com/",
            (valid as RedirectUrlValidation.Valid).normalizedUrl,
        )

        val validHttp = WebsiteBlockerUiBuilder.validateRedirectUrlInput("http://example.org/study")
        assertTrue(validHttp is RedirectUrlValidation.Valid)

        assertEquals(
            RedirectUrlValidation.Invalid,
            WebsiteBlockerUiBuilder.validateRedirectUrlInput("example.com"),
        )
        assertEquals(
            RedirectUrlValidation.Invalid,
            WebsiteBlockerUiBuilder.validateRedirectUrlInput("javascript:alert(1)"),
        )
        assertEquals(
            RedirectUrlValidation.Invalid,
            WebsiteBlockerUiBuilder.validateRedirectUrlInput("https://"),
        )
    }
}
