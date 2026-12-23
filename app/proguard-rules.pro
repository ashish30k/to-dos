# Keep AppFunctions service entry point, KSP-generated concrete service,
# inventory, registries, and serializable parameter/result models.
-keep class com.example.todoapp.ai.** { *; }
-keep class appfunctions_aggregated_deps.** { *; }
-keep @androidx.appfunctions.AppFunctionSerializable class * { *; }
-keep @androidx.appfunctions.AppFunctionServiceEntryPoint class * { *; }
-keep class * extends androidx.appfunctions.AppFunctionService { *; }

# Preserve Kotlin metadata and annotations used by AppFunctions/Room
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Room database implementations & entity constructors
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**
