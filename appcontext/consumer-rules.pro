# Keep AppContextInitializer and its public no-arg constructor for androidx.startup
# reflection instantiation from the merged AndroidManifest.xml.
-keep class com.happycodelucky.appcontext.AppContextInitializer {
    public <init>();
}
