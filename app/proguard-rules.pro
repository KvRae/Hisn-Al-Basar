# The model runtime's native code finds its classes by name. Without this, the optimised app ends as soon
# as a model loads.
-keep class com.google.ai.edge.litert.** { *; }
