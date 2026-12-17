-keep class com.example.casosemestral.network.**Dto { *; }
-keep class com.example.casosemestral.network.CountryDto { *; }
-keep class com.example.casosemestral.data.local.** { *; }
-keepclassmembers,allowoptimization class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
