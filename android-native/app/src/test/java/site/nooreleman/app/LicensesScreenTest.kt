package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.hasTestTag
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * شاشة المصادر والتراخيص: الشروط اللي بتفرضها الرخص لازم تكون ظاهرة للنص،
 * مش في ملف NOTICE في المستودع بس.
 *
 * (النسخة دي مكتوبة على التوقيع اللي في main — `LicensesScreen()` من غير
 * معاملات — وباستخدام الـtags الحقيقية `screen-licenses` و`license-<name>`.)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class LicensesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open() {
        rule.setContent { NoorTheme { LicensesScreen() } }
        rule.waitForIdle()
    }

    @Test
    fun theScreenOpens() {
        open()
        rule.onNodeWithTag("screen-licenses").assertIsDisplayed()
    }

    @Test
    fun theTanzilEntryIsShown() {
        open()
        rule.onNodeWithTag("license-Tanzil Quran Text").assertIsDisplayed()
    }

    @Test
    fun theQuranTextLicenceSaysChangingItIsNotAllowed() {
        open()
        // شرط Tanzil الأساسي: التغيير ممنوع. لازم يبان للمستخدم مش في NOTICE بس.
        rule.onNodeWithText("CHANGING IT IS NOT ALLOWED", substring = true).assertExists()
    }

    @Test
    fun theFontLicencesAreShown() {
        open()
        val list = rule.onNode(hasTestTag("screen-licenses"))
        list.performScrollToNode(hasTestTag("license-Amiri"))
        rule.onNodeWithTag("license-Amiri").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("license-Fustat"))
        rule.onNodeWithTag("license-Fustat").assertIsDisplayed()
    }

    /**
     * Play Store بيطلب إن سياسة الخصوصية تكون متاحة من جوه التطبيق. السطر
     * بيفتح اللينك المنشور في المتصفح (مفيش WebView)، والبورتال بيتأكد إن
     * اللي بيتفتح هو نفس عنوان السياسة بالحرف.
     */
    @Test
    fun thePrivacyLinkOpensThePublishedPolicyInTheBrowser() {
        val opened = mutableListOf<String>()
        val recorder = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        rule.setContent {
            NoorTheme {
                CompositionLocalProvider(LocalUriHandler provides recorder) {
                    LicensesScreen()
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("link-privacy").assertIsDisplayed()
        rule.onNodeWithTag("link-privacy").performClick()
        assertEquals(listOf("https://nooreleman.site/privacy"), opened)
    }
}
