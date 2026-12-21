-keep class com.razy.browser.RustCore {
    public static final com.razy.browser.RustCore INSTANCE;
    private <methods>;
    public <methods>;
}

# Preserve JNI entry methods and their native names.
-keepnames class com.razy.browser.RustCore
-keepclassmembers class com.razy.browser.RustCore {
    private native <methods>;
}
