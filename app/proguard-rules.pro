# Expense keeps all data local. No reflection-based serialization is used at runtime
# beyond kotlinx.serialization's generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
