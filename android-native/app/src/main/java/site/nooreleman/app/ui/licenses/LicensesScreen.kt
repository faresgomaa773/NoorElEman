package site.nooreleman.app.ui.licenses

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * مصادر وتراخيص — مش صفحة شكلية.
 *
 * نص القرآن اللي بنشحنه من مشروع تنزيل بشرط في رخصته: ذكر المصدر، ولينك
 * لـtanzil.net، ونص حقوق النشر. الشاشة دي هي الوفاء بالشرط ده، ولازم تفضل
 * متاحة من غير ما المستخدم يدوّر عليها.
 *
 * أي مورد جديد (بيانات تخطيط، خط، ترجمة) بيتسجل هنا بنص رخصته قبل الشحن.
 */
@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-licenses")
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            Text(
                text = "مصادر وتراخيص",
                style = MaterialTheme.typography.displayLarge,
                color = NoorColors.Ink,
                modifier = Modifier.testTag("licenses-title"),
            )
            Text(
                text = "كل حاجة بنشحنها في التطبيق مذكورة هنا برخصتها.",
                style = MaterialTheme.typography.bodyMedium,
                color = NoorColors.InkSoft,
            )

            BackRow(onBack)

            Section(
                title = "نص القرآن",
                tag = "license-tanzil",
                body = """
                    Tanzil Quran Text
                    Copyright (C) 2007-2021 Tanzil Project
                    License: Creative Commons Attribution 3.0

                    This copy of the Quran text is carefully produced, highly verified and continuously monitored by a group of specialists in Tanzil Project.

                    TERMS OF USE:
                    - Permission is granted to copy and distribute verbatim copies of this text, but CHANGING IT IS NOT ALLOWED.
                    - This Quran text can be used in any website or application, provided that its source (Tanzil Project) is clearly indicated, and a link is made to tanzil.net to enable users to keep track of changes.
                    - This copyright notice shall be included in all verbatim copies of the text, and shall be reproduced appropriately in all files derived from or containing substantial portion of this text.
                """.trimIndent(),
                links = listOf("tanzil.net" to "https://tanzil.net"),
                note = "النص المنشور في التطبيق مطابق للنص الأصلي من غير أي تعديل.",
            )

            Section(
                title = "خط الصفحة",
                tag = "license-font",
                body = """
                    Amiri Quran
                    Copyright 2010-2022 The Amiri Quran Project Authors
                    Licensed under the SIL Open Font License, Version 1.1.
                """.trimIndent(),
                links = listOf("SIL OFL 1.1" to "https://openfontlicense.org"),
                note = "خط الصفحة في وضع المصحف، وممكن يتبدّل بخط تاني بنفس الرخصة.",
            )

            Section(
                title = "مكان لأي مورد جديد",
                tag = "license-placeholder",
                body = "أي بيانات أو خط أو ترجمة تتضاف بعد كده بتتكتب هنا بنص رخصتها قبل الشحن.",
                links = emptyList(),
                note = null,
            )

            Text(
                text = "آخر تحديث للشاشة دي مع كل مورد جديد.",
                style = MaterialTheme.typography.labelSmall,
                color = NoorColors.InkMuted,
            )
        }
    }
}

@Composable
private fun BackRow(onBack: () -> Unit) {
    Text(
        text = "رجوع",
        style = MaterialTheme.typography.labelMedium,
        color = NoorColors.Emerald500,
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .clickable(onClick = onBack)
            .padding(horizontal = NoorSpacing.sm)
            .testTag("licenses-back"),
    )
}

@Composable
private fun Section(
    title: String,
    tag: String,
    body: String,
    links: List<Pair<String, String>>,
    note: String?,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NoorColors.Surface, RoundedCornerShape(14.dp))
            .padding(NoorSpacing.md)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = NoorColors.Ink)
        Text(
            text = body,
            style = MaterialTheme.typography.labelSmall,
            color = NoorColors.InkSoft,
            modifier = Modifier.testTag("$tag-body"),
        )
        links.forEach { (label, url) ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NoorColors.Emerald500,
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }
                    .testTag("$tag-link-$label"),
            )
        }
        if (note != null) {
            Text(note, style = MaterialTheme.typography.labelSmall, color = NoorColors.InkMuted)
        }
    }
}
