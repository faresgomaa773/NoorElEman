# R8 على الـrelease. القواعد هنا صريحة ومحدودة، وكل قاعدة ليها سبب.

# أسطر الأخطاء تفضل مقروءة في تقارير الـcrash.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# مفيش Room ولا reflection في الموديل: القاعدة بتتفتح بـSQLiteDatabase مباشرة
# (android.database.sqlite) وكل الاستعلامات SQL مكتوبة بالنص، فمفيش أسماء
# كلاسات أو حقول بتتقري بالاسم. علشان كده مفيش keep للـentities.

# خدمات وأجهزة الmanifest بتتحفظ تلقائيًا من AGP، بس بنثبّت اللي بيتنادى من
# النظام أو من الـnotification/الـalarm بالاسم.
-keep class site.nooreleman.app.MainActivity { *; }
-keep class site.nooreleman.app.NoorApplication { *; }
-keep class site.nooreleman.app.audio.QuranPlaybackService { *; }
-keep class site.nooreleman.app.notifications.AlarmReceiver { *; }
-keep class site.nooreleman.app.notifications.BootReceiver { *; }

# Media3: الخدمة بتبني الـsession من الـmanifest والـmedia session بتتقري
# بالـreflection جوّه المكتبة.
-keep class androidx.media3.session.** { *; }
-dontwarn androidx.media3.**

# Compose: القواعد بتيجي مع المكتبات، بس الـ@Composable lambda classes
# محتاجة أسماءها تفضل زي ما هي في الـstack traces.
-keepclassmembers class ** {
    @androidx.compose.runtime.Composable <methods>;
}

# Room opens WorkManager's generated database by reflection during provider startup.
# R8 full mode must retain both the discoverable class name and the no-arg constructor.
-keep class androidx.work.impl.WorkDatabase_Impl {
    <init>();
}
-keepnames class androidx.work.impl.WorkDatabase

# WorkManager also creates persisted jobs by name after process restarts.
-keep class site.nooreleman.app.data.** extends androidx.work.ListenableWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}
