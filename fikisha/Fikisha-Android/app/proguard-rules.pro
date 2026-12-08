# Fonctions appelées depuis l'interface web : ne pas les renommer
-keepattributes JavascriptInterface
-keepclassmembers class com.hybrilink.fikisha.natif.Pont {
    @android.webkit.JavascriptInterface <methods>;
}
