package site.nooreleman.app.ui.licenses

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * سجل واحد لكل مكوّن خارجي دخل التطبيق.
 * الترخيص مكتوب هنا وفي NOTICE، والرابط هو مصدر النص الأصلي.
 */
data class LicenseEntry(
    val name: String,
    val usage: String,
    val license: String,
    val url: String,
    val attribution: String? = null,
)

val appLicenses: List<LicenseEntry> = listOf(
    LicenseEntry(
        name = "نص المصحف الشريف",
        usage = "نص القرآن الكريم داخل قاعدة البيانات المحلية quran.db",
        license = "CC BY 3.0",
        url = "https://tanzil.net",
        attribution = "المصدر: مشروع تنزيل (Tanzil.net). النص بترخيص Creative Commons Attribution 3.0، والاستخدام يتطلب ذكر المصدر والرابط، وده اللي بنعمله هنا.",
    ),
    LicenseEntry(
        name = "خط أميري (Amiri)",
        usage = "خط نص الآيات",
        license = "SIL Open Font License 1.1",
        url = "https://github.com/aliftype/amiri",
        attribution = "Copyright 2010-2022 The Amiri Project Authors. استخدام حر مع ذكر الترخيص، وممنوع بيع الخط لوحده.",
    ),
    LicenseEntry(
        name = "خط فسطاط (Fustat)",
        usage = "خط واجهة التطبيق",
        license = "SIL Open Font License 1.1",
        url = "https://github.com/Kief-Type-Foundry/Fustat",
        attribution = "Copyright 2024 The Fustat Project Authors. تصميم Mohamed Gaber وLaura Garcia Mut وKhaled Hosny.",
    ),
    LicenseEntry(
        name = "Jetpack Compose وMaterial 3",
        usage = "بناء الواجهات",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx",
        attribution = "Copyright The Android Open Source Project.",
    ),
    LicenseEntry(
        name = "Kotlin وCoroutines",
        usage = "لغة التطبيق",
        license = "Apache License 2.0",
        url = "https://kotlinlang.org",
        attribution = "Copyright JetBrains s.r.o.",
    ),
    LicenseEntry(
        name = "AndroidX Media3",
        usage = "تشغيل الصوت في الخلفية",
        license = "Apache License 2.0",
        url = "https://github.com/androidx/media",
        attribution = "Copyright The Android Open Source Project.",
    ),
    LicenseEntry(
        name = "Navigation Compose",
        usage = "التنقل بين الشاشات",
        license = "Apache License 2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/navigation",
        attribution = "Copyright The Android Open Source Project.",
    ),
    LicenseEntry(
        name = "Robolectric",
        usage = "اختبارات الواجهة على الكمبيوتر (مش بيتشحن في التطبيق)",
        license = "MIT License",
        url = "https://robolectric.org",
    ),
    LicenseEntry(
        name = "JUnit 4 وAndroidX Test",
        usage = "الاختبارات (مش بتتشحن في التطبيق)",
        license = "Eclipse Public License 1.0 / Apache License 2.0",
        url = "https://junit.org/junit4",
    ),
)

/** شاشة «مصادر وتراخيص» — شرط كل ترخيص بنستخدمه. */
@Composable
fun LicensesScreen(modifier: Modifier = Modifier) {
    val opener = LocalUriHandler.current

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-licenses")
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    Text(
                        text = "مصادر وتراخيص",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "كل مكوّن خارجي في التطبيق، بترخيصه ومصدره. اضغط على السطر تفتح المصدر الأصلي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(appLicenses, key = { it.name }) { entry ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NoorRadius.card))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
                        .clickable { opener.openUri(entry.url) }
                        .padding(NoorSpacing.lg)
                        .testTag("license-${entry.name}"),
                    verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = entry.license,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = NoorSpacing.sm, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = entry.usage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    entry.attribution?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = entry.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = NoorSpacing.xs)
                            .clickable { opener.openUri(entry.url) }
                            .padding(vertical = NoorSpacing.xs),
                    )
                }
            }
        }
    }
}
