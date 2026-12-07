# Keep kotlinx.serialization models and Navigation 3 route keys
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.barcodesaver.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.barcodesaver.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.barcodesaver.app.data.SavedBarcode** { *; }
-keep,includedescriptorclasses class com.barcodesaver.app.data.BarcodeFormatType** { *; }
-keep,includedescriptorclasses class com.barcodesaver.app.MainRoute** { *; }
-keep,includedescriptorclasses class com.barcodesaver.app.ScannerRoute** { *; }
-keep,includedescriptorclasses class com.barcodesaver.app.DetailRoute** { *; }
