# RevenueCat
-keep class com.revenuecat.purchases.** { *; }
-dontwarn com.revenuecat.purchases.**

# Play In-App Review
-keep class com.google.android.play.core.review.** { *; }
-dontwarn com.google.android.play.core.**

# Game models (persisted / reflected names stay stable)
-keep class com.solosoft.cluefiles.game.model.** { *; }
-keepclassmembers enum * { *; }

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
