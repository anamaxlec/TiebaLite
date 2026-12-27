# 代码混淆压缩比，在0~7之间
-optimizationpasses 5

#google推荐算法
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
# 避免混淆Annotation、内部类、泛型、匿名类
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod,Exceptions
# 重命名抛出异常时的文件名称
-renamesourcefileattribute Source
# 抛出异常时保留代码行号
-keepattributes SourceFile,LineNumberTable

# 保持自定义控件类不被混淆
-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public <init>(android.content.Context, android.util.AttributeSet, int, int);
    public void set*(...);
    *** get*();
}

# 保留R下面的资源
-keepclassmembers class **.R$* {
    public static <fields>;
}
# 保留四大组件，自定义的Application等这些类不被混淆
# -keep public class * extends android.app.Fragment
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# 对于带有回调函数的onXXEvent、**On*Listener的，不能被混淆
-keepclassmembers class * {
    void *(**On*Event);
    void *(**On*Listener);
}
# 保留本地native方法不被混淆
-keepclasseswithmembers class * {
    native <methods>;
}

# 保留Parcelable序列化类不被混淆
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

-keepclassmembers class * implements java.io.Serializable {
   static final long serialVersionUID;
   private static final java.io.ObjectStreamField[]   serialPersistentFields;
   private void writeObject(java.io.ObjectOutputStream);
   private void readObject(java.io.ObjectInputStream);
   java.lang.Object writeReplace();
   java.lang.Object readResolve();
}

#assume no side effects:删除android.util.Log输出的日志
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}

# Keep navigation destination
-keep public class * extends com.huanchengfly.tieba.post.ui.page.Destination
-keep public class * extends com.huanchengfly.tieba.post.ui.page.main.MainDestination

# WebView
-keepclassmembers class * extends android.webkit.WebViewClient {
    public void *(android.webkit.WebView, java.lang.String, android.graphics.Bitmap);
    public boolean *(android.webkit.WebView, java.lang.String);
}
-keepclassmembers class * extends android.webkit.WebViewClient {
    public void *(android.webkit.WebView, java.lang.String);
}

-keep,allowobfuscation,allowoptimization class com.huanchengfly.tieba.post.core.network.model.** { *; }

# uCrop
-dontwarn com.yalantis.ucrop**
-keep class com.yalantis.ucrop** { *; }
-keep interface com.yalantis.ucrop** { *; }

# kotlin
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    static void checkParameterIsNotNull(java.lang.Object, java.lang.String);
}

# Keep `Companion` object fields of serializable classes.
# This avoids serializer lookup through `getDeclaredClasses` as done for named companion objects.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Keep `serializer()` on companion objects (both default and named) of serializable classes.
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep `INSTANCE.serializer()` of serializable objects.
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# @Serializable and @Polymorphic are used at runtime for polymorphic serialization.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# =============================================================================
# R8 Sideload / Release hardening: reflection, navigation keys, serialization,
# Room generated DB / WorkManager, WebView JS bridge, and non-ASCII file names.
# =============================================================================


# Navigation 3 NavKeySerializer persists and restores NavKeys via Class.forName(className) +
# kotlinx.serialization.serializer(KClass). Destination subclasses must keep exact class names,
# constructors, and generated serializers so state restoration / deep links never crash.
-keepnames @kotlinx.serialization.Serializable class *
-keepnames class * implements androidx.navigation3.runtime.NavKey
-keepclassmembers,allowobfuscation class * extends androidx.navigation3.runtime.NavKey {
    public static final <1>$Companion Companion;
    public static ** serializer(...);
    public <init>(...);
}
-keep,allowoptimization,allowshrinking class com.huanchengfly.tieba.post.ui.page.Destination$** { *; }
-keep,allowoptimization,allowshrinking class com.huanchengfly.tieba.post.ui.page.main.MainDestination$** { *; }

# All @Serializable classes: keep constructors, companion serializers and fields used by Wire / JSON.
-keep,allowobfuscation,allowshrinking class com.huanchengfly.tieba.post.core.network.model.** { *; }
-keep,allowobfuscation,allowshrinking class com.huanchengfly.tieba.post.core.network.source.** { *; }
-keepclassmembers,allowobfuscation class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Wire ProtoAdapter.get(Class) looks up public static field "ADAPTER" by exact name.
-keepclassmembers class * extends com.squareup.wire.Message {
    public static com.squareup.wire.ProtoAdapter ADAPTER;
}
-keepclassmembers class * extends com.squareup.wire.EnumAdapter {
    *;
}

# kotlin.reflect property / copy() reflection (SettingsSaver, TiebaWebView route::class serializer)
-keepclassmembers class com.huanchengfly.tieba.post.core.data.model.settings.** {
    <fields>;
    <init>(...);
    *** copy(...);
}
-keep class kotlin.reflect.KProperty { *; }

# Room database implementation class and AutoMigration specs instantiated via reflection
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
-keepnames class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.migration.AutoMigrationSpec { <init>(); }
-keep class androidx.room.** { *; }

# WorkManager Database / InputMerger / HiltWorkerFactory instantiation
-keep class androidx.work.impl.WorkDatabase_Impl { <init>(); }
-keep class androidx.work.impl.WorkDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class com.huanchengfly.tieba.post.workers.** { *; }
-keep class androidx.hilt.work.** { *; }

# androidx.startup Initializers (ShortcutInitializer discovered from AndroidManifest metadata)
-keep class * extends androidx.startup.Initializer {
    public <init>();
}
-keepnames class * extends androidx.startup.Initializer

# WebView Javascript interfaces and callbacks
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-dontwarn org.chromium.**

# uCrop / image viewer Activities
-keep class com.yalantis.ucrop.** { *; }
-dontwarn com.yalantis.ucrop.**

# Coil, OkHttp, Okio, Media3 internal optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.naming.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.**
-dontwarn coil3.**
-dontwarn androidx.media3.**
-dontwarn androidx.compose.ui.tooling.**
