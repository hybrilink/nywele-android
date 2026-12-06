# Fonctions appelées depuis l'interface web : ne pas les renommer
-keepattributes JavascriptInterface
-keepclassmembers class com.hybrilink.nywele.natif.Pont {
    @android.webkit.JavascriptInterface <methods>;
}
