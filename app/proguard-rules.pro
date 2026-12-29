# The model runtime's native code finds its classes by name. Without this, the optimised app ends as soon
# as a model loads.
-keep class !com.google.ai.edge.litert.deployment.**,com.google.ai.edge.litert.** { *; }

# Downloads models through Google Play, whose libraries are left out. Hisn never uses it.
-dontwarn com.google.android.gms.tasks.**
-dontwarn com.google.android.play.core.aipacks.**
