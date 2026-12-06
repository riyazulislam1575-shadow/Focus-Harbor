# Focus Harbor ProGuard / R8 rules
# Keep Room entities & Kotlinx Serialization models when minification is enabled later.
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
