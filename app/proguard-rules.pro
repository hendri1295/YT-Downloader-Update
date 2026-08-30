# Add project specific ProGuard rules here.

# Keep Room generated classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep the CallScreeningService so the system can bind to it after obfuscation.
-keep class com.hendri.callblocker.service.CallBlockingService { *; }
