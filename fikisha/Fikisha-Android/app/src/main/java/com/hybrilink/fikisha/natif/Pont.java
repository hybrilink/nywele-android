package com.hybrilink.fikisha.natif;

import android.webkit.JavascriptInterface;

/** Fonctions du téléphone accessibles depuis l'interface : window.FikishaNatif.xxx() */
class Pont {

    private final MainActivity a;

    Pont(MainActivity activite) {
        a = activite;
    }

    @JavascriptInterface
    public String version() {
        return BuildConfig.VERSION_NAME;
    }

    @JavascriptInterface
    public boolean enArrierePlan() {
        return !a.auPremierPlan;
    }

    @JavascriptInterface
    public String etatNotifications() {
        return a.etatNotifications();
    }

    @JavascriptInterface
    public void demanderNotifications() {
        a.runOnUiThread(a::demanderNotifications);
    }

    @JavascriptInterface
    public void notifier(String titre, String texte, boolean urgent) {
        Notifs.montrer(a, titre, texte, urgent);
    }

    @JavascriptInterface
    public void effacer() {
        Notifs.effacer(a);
    }

    @JavascriptInterface
    public void parler(String texte, boolean urgent) {
        a.runOnUiThread(() -> a.parler(texte, urgent));
    }

    @JavascriptInterface
    public void partager(String texte) {
        a.runOnUiThread(() -> a.partager(texte));
    }
}
