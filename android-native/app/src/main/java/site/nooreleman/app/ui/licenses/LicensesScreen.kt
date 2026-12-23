package site.nooreleman.app.ui.licenses

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * لينك سياسة الخصوصية المنشورة. Play Store بيطلب إن السياسة تكون متاحة من
 * جوه التطبيق نفسه، مش لينك في صفحة المتجر بس. مفيش WebView: اللينك بيتفتح
 * في المتصفح.
 */
const val PRIVACY_POLICY_URL = "https://nooreleman.site/privacy"

/**
 * سجل واحد لكل مكوّن خارجي دخل التطبيق.
 * كل اسم وترخيص وسطر copyright مكتوب حرفيًا زي ما هو في المصدر (pom أو صفحة
 * الترخيص)، ومتعزول اتجاهيًا عند العرض عشان ما يتعكسش ولا يتكسر في واجهة RTL.
 */
data class LicenseEntry(
    val name: String,
    val licenseId: String,
    val licenseName: String,
    val usage: String,
    val url: String,
    val copyright: String? = null,
    val credits: String? = null,
)

val appLicenses: List<LicenseEntry> = listOf(
    LicenseEntry(
        name = "Tanzil Quran Text",
        licenseId = "CC BY 3.0",
        licenseName = "Creative Commons Attribution 3.0",
        usage = "نص القرآن من مشروع تنزيل \u2066Tanzil.net\u2069، محفوظ محليًا في قاعدة البيانات \u2066quran.db\u2069. النص مرخّص بموجب \u2066CC BY 3.0\u2069، وهذا الترخيص يشترط ذكر المصدر والرابط، ويشترط كذلك نقل شرط عدم التغيير: CHANGING IT IS NOT ALLOWED — النص مش بيتعدّل ولا بيتقطّع.",
        url = "https://tanzil.net",
    ),
    LicenseEntry(
        name = "Amiri",
        licenseId = "OFL-1.1",
        licenseName = "SIL Open Font License 1.1",
        usage = "خط نص الآيات وواجهة النص المنسوخ.",
        url = "https://github.com/aliftype/amiri",
        copyright = "Copyright 2010-2022 The Amiri Project Authors (https://github.com/aliftype/amiri).",
    ),
    LicenseEntry(
        name = "Amiri Quran",
        licenseId = "OFL-1.1",
        licenseName = "SIL Open Font License 1.1",
        usage = "خط نص الآيات في القارئ ووضع صفحة المصحف (\u2066amiri_quran.ttf\u2069). نفس عائلة أميري ونسختها المعدّة لعلامات الضبط القرآني.",
        url = "https://github.com/aliftype/amiri",
        copyright = "Copyright 2010-2022 The Amiri Project Authors (https://github.com/aliftype/amiri).",
    ),
    LicenseEntry(
        name = "KFGQPC HAFS Uthmanic Script",
        licenseId = "KFGQPC EULA",
        licenseName = "KFGQPC Electronic End-User License Agreement (2010)",
        usage = "خط نص الآيات في القارئ ووضع صفحة المصحف (\u2066kfgqpc_hafs.ttf\u2069)، الإصدار 2.2. الاتفاقية بتسمح بالاستخدام والنسخ والتوزيع مجانًا، وبتمنع بيع الخط نفسه أو تعديله أو فكّه، فالملف بيتشحن زي ما هو بالظبط بدون subsetting. النص الكامل في \u2066assets/licenses/kfgqpc-hafs-EULA.txt\u2069.",
        url = "https://qurancomplex.gov.sa",
        copyright = "Copyright (c) 2010 by King Fahd Glorious Quran Printing Complex (KFGQPC), AlMadinah AlMunawarrah, Kingdom of Saudi Arabia. All Rights Reserved.",
    ),
    LicenseEntry(
        name = "Fustat",
        licenseId = "OFL-1.1",
        licenseName = "SIL Open Font License 1.1",
        usage = "خط واجهة التطبيق.",
        url = "https://github.com/Kief-Type-Foundry/Fustat",
        copyright = "Copyright 2024 The Fustat Project Authors (https://github.com/Kief-Type-Foundry/Fustat)",
        credits = "Mohamed Gaber, Laura Garcia Mut, Khaled Hosny",
    ),
    LicenseEntry(
        name = "AndroidX Material Icons",
        licenseId = "Apache-2.0",
        licenseName = "The Apache Software License, Version 2.0",
        usage = "أيقونات الواجهة (\u2066material-icons-extended\u2069) في الرئيسية والأقسام.",
        url = "https://developer.android.com/jetpack/androidx",
        copyright = "Copyright (C) 2019 The Android Open Source Project.",
    ),
    LicenseEntry(
        name = "Compose UI",
        licenseId = "Apache-2.0",
        licenseName = "The Apache Software License, Version 2.0",
        usage = "بناء واجهات التطبيق.",
        url = "https://developer.android.com/jetpack/androidx",
    ),
    LicenseEntry(
        name = "Compose Material3 Components",
        licenseId = "Apache-2.0",
        licenseName = "The Apache Software License, Version 2.0",
        usage = "مكوّنات الواجهة الجاهزة.",
        url = "https://developer.android.com/jetpack/androidx",
    ),
    LicenseEntry(
        name = "Compose Navigation",
        licenseId = "Apache-2.0",
        licenseName = "The Apache Software License, Version 2.0",
        usage = "التنقل بين الشاشات.",
        url = "https://developer.android.com/jetpack/androidx",
    ),
    LicenseEntry(
        name = "Activity Compose",
        licenseId = "Apache-2.0",
        licenseName = "The Apache Software License, Version 2.0",
        usage = "ربط الواجهة بنشاط أندرويد.",
        url = "https://developer.android.com/jetpack/androidx",
    ),
    LicenseEntry(
        name = "Media3 ExoPlayer module",
        licenseId = "Apache-2.0",
        licenseName = "The Apache Software License, Version 2.0",
        usage = "تشغيل الصوت في الخلفية.",
        url = "https://github.com/androidx/media",
    ),
    LicenseEntry(
        name = "Kotlin Stdlib",
        licenseId = "Apache-2.0",
        licenseName = "Apache-2.0",
        usage = "لغة التطبيق ومكتبته القياسية.",
        url = "https://kotlinlang.org/",
    ),
    LicenseEntry(
        name = "robolectric",
        licenseId = "MIT",
        licenseName = "The MIT License",
        usage = "اختبارات الواجهة على الحاسوب، ولا تُشحن داخل التطبيق.",
        url = "https://robolectric.org",
    ),
    LicenseEntry(
        name = "JUnit",
        licenseId = "EPL-1.0",
        licenseName = "Eclipse Public License 1.0",
        usage = "الاختبارات، ولا تُشحن داخل التطبيق.",
        url = "https://junit.org/junit4",
    ),
    LicenseEntry(
        name = "Adhan",
        licenseId = "MIT",
        licenseName = "The MIT License",
        usage = "خوارزمية حساب مواقيت الصلاة، منقولة إلى Kotlin جوه التطبيق، والمواقيت بتتحسب على الجهاز بدون نت.",
        url = "https://github.com/batoulapps/adhan-js",
        copyright = "Copyright (c) 2016 Batoul Apps",
    ),
)

@Composable
private fun LatinText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = "\u2066$text\u2069",
            style = style,
            color = color,
            modifier = modifier,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
        )
    }
}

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
            contentPadding = PaddingValues(vertical = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    Text(
                        text = "مصادر وتراخيص",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "كل مكوّن خارجي في التطبيق، بترخيصه ومصدره. اضغط على السطر لتفتح المصدر الأصلي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "privacy") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NoorRadius.card))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
                        .clickable { opener.openUri(PRIVACY_POLICY_URL) }
                        .heightIn(min = MinTouchTarget)
                        .padding(NoorSpacing.lg)
                        .testTag("link-privacy"),
                    verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                ) {
                    Text(
                        text = "سياسة الخصوصية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "إيه اللي بيتخزن على جهازك، وإيه اللي بيتبعت للسيرفر، وإزاي تمسح بياناتك. بتفتح في المتصفح.",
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
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LatinText(
                            text = entry.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = entry.licenseId,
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
                    LatinText(
                        text = entry.licenseName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = entry.usage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    entry.credits?.let {
                        LatinText(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    entry.copyright?.let {
                        LatinText(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    LatinText(
                        text = entry.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinTouchTarget)
                            .clickable { opener.openUri(entry.url) }
                            .padding(vertical = NoorSpacing.xs),
                    )
                }
            }
        }
    }
}
