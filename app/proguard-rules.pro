# TRACE Black Box ProGuard Rules
# Keep data models serialized/used in SQLite / reflection
-keep class com.trace.blackbox.domain.model.** { *; }
-keepclassmembers class com.trace.blackbox.domain.model.** { *; }

