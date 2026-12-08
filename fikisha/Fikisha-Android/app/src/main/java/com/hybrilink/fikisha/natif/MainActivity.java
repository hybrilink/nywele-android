package com.hybrilink.fikisha.natif;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.ViewGroup;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Écran unique de l'application : affiche l'interface Fikisha embarquée dans l'APK
 * et lui donne accès aux fonctions du téléphone (position, appareil photo,
 * notifications, appels, WhatsApp, bouton retour).
 */
public class MainActivity extends ComponentActivity {

    static final String HOTE = "appassets.androidplatform.net";
    static final String ACCUEIL = "https://" + HOTE + "/www/index.html";

    private WebView web;
    private boolean pret = false;
    boolean auPremierPlan = false;

    private ValueCallback<Uri[]> choixFichiers;
    private File fichierCapture;
    private final List<Object[]> geoEnAttente = new ArrayList<>();

    private WebViewAssetLoader chargeur;
    private PermissionRequest demandeMicro;
    private TextToSpeech voix;
    private boolean voixPrete = false;

    private final ActivityResultLauncher<String[]> permissionsPosition = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), resultat -> {
                boolean ok = resultat.containsValue(Boolean.TRUE) || aLaPosition();
                for (Object[] g : geoEnAttente) {
                    ((GeolocationPermissions.Callback) g[1]).invoke((String) g[0], ok, false);
                }
                geoEnAttente.clear();
                if (!ok) Toast.makeText(this, R.string.position_refusee, Toast.LENGTH_LONG).show();
            });

    private final ActivityResultLauncher<String> permissionNotifications = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), ok -> repondreNotifications());

    private final ActivityResultLauncher<String> permissionMicro = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), ok -> {
                PermissionRequest d = demandeMicro;
                demandeMicro = null;
                if (d == null) return;
                if (ok) d.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                else {
                    d.deny();
                    Toast.makeText(this, R.string.micro_refuse, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Intent> selecteur = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), res -> {
                ValueCallback<Uri[]> rappel = choixFichiers;
                choixFichiers = null;
                if (rappel == null) return;
                Uri[] uris = null;
                if (res.getResultCode() == Activity.RESULT_OK) {
                    Intent d = res.getData();
                    ClipData clip = d != null ? d.getClipData() : null;
                    if (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0).getUri() != null) {
                        List<Uri> liste = new ArrayList<>();
                        for (int i = 0; i < clip.getItemCount(); i++) {
                            Uri u = clip.getItemAt(i).getUri();
                            if (u != null) liste.add(u);
                        }
                        uris = liste.toArray(new Uri[0]);
                    } else if (d != null && d.getData() != null) {
                        uris = new Uri[]{d.getData()};
                    } else if (fichierCapture != null && fichierCapture.length() > 0) {
                        uris = new Uri[]{uriDe(fichierCapture)};
                    }
                }
                fichierCapture = null;
                rappel.onReceiveValue(uris);
            });

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle etat) {
        SplashScreen ecranDemarrage = SplashScreen.installSplashScreen(this);
        super.onCreate(etat);
        ecranDemarrage.setKeepOnScreenCondition(() -> !pret);
        new Handler(Looper.getMainLooper()).postDelayed(() -> pret = true, 4000);

        int fond = ContextCompat.getColor(this, R.color.fond);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(fond, Color.BLACK),
                SystemBarStyle.light(fond, Color.BLACK));
        Notifs.creerCanaux(this);

        chargeur = new WebViewAssetLoader.Builder()
                .setDomain(HOTE)
                .addPathHandler("/www/", new PagesLocales(this))
                .build();

        FrameLayout cadre = new FrameLayout(this);
        cadre.setBackgroundColor(fond);
        web = new WebView(this);
        web.setBackgroundColor(fond);
        cadre.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(cadre);
        ViewCompat.setOnApplyWindowInsetsListener(cadre, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setTextZoom(100);
        s.setUserAgentString(s.getUserAgentString() + " FikishaNatif/" + BuildConfig.VERSION_NAME);
        web.addJavascriptInterface(new Pont(this), "FikishaNatif");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return chargeur.shouldInterceptRequest(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (HOTE.equals(u.getHost())) return false;
                ouvrirAilleurs(u);
                return true;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                pret = true;
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                // Le moteur web s'est arrêté (mémoire) : on repart proprement.
                ((ViewGroup) v.getParent()).removeView(v);
                v.destroy();
                recreate();
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origine, GeolocationPermissions.Callback rappel) {
                if (aLaPosition()) {
                    rappel.invoke(origine, true, false);
                    return;
                }
                boolean dejaDemande = !geoEnAttente.isEmpty();
                geoEnAttente.add(new Object[]{origine, rappel});
                if (!dejaDemande) {
                    permissionsPosition.launch(new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
                }
            }

            @Override
            public void onPermissionRequest(PermissionRequest demande) {
                // Appels vocaux de l'application : seul le micro est autorisé
                runOnUiThread(() -> {
                    if (!Arrays.asList(demande.getResources()).contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                        demande.deny();
                        return;
                    }
                    if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                        demande.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                        return;
                    }
                    if (demandeMicro != null) demandeMicro.deny();
                    demandeMicro = demande;
                    permissionMicro.launch(Manifest.permission.RECORD_AUDIO);
                });
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> rappel, FileChooserParams p) {
                return choisirFichiers(rappel, p);
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                web.evaluateJavascript("(window.fikishaRetour && window.fikishaRetour()) ? 1 : 0", r -> {
                    if ("1".equals(r)) return;
                    if (web.canGoBack()) web.goBack();
                    else moveTaskToBack(true); // garde l'appli vivante pour recevoir les commandes
                });
            }
        });

        web.loadUrl(ACCUEIL);
    }

    /* ---------- Photos et fichiers ---------- */

    private boolean choisirFichiers(ValueCallback<Uri[]> rappel, WebChromeClient.FileChooserParams p) {
        if (choixFichiers != null) choixFichiers.onReceiveValue(null);
        choixFichiers = rappel;
        fichierCapture = null;

        String accepte = android.text.TextUtils.join(",", p.getAcceptTypes()).toLowerCase(Locale.ROOT).trim();
        boolean images = accepte.isEmpty() || accepte.contains("image");
        boolean videos = accepte.contains("video");

        try {
            // Le site demande l'appareil photo directement (selfie, scan de la carte) : on l'ouvre.
            if (p.isCaptureEnabled() && (images || videos)) {
                Intent capture = videos && !images ? intentCapture(MediaStore.ACTION_VIDEO_CAPTURE, ".mp4")
                        : intentCapture(MediaStore.ACTION_IMAGE_CAPTURE, ".jpg");
                if (capture != null) {
                    selecteur.launch(capture);
                    return true;
                }
            }
            Intent galerie = p.createIntent();
            galerie.addCategory(Intent.CATEGORY_OPENABLE);
            if (p.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                galerie.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            }
            Intent choix = Intent.createChooser(galerie, getString(R.string.choisir_fichier));
            Intent capture = images ? intentCapture(MediaStore.ACTION_IMAGE_CAPTURE, ".jpg")
                    : videos ? intentCapture(MediaStore.ACTION_VIDEO_CAPTURE, ".mp4") : null;
            if (capture != null) choix.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{capture});
            selecteur.launch(choix);
            return true;
        } catch (Exception e) {
            choixFichiers = null;
            fichierCapture = null;
            return false;
        }
    }

    private Intent intentCapture(String action, String extension) {
        Intent i = new Intent(action);
        if (i.resolveActivity(getPackageManager()) == null) return null;
        try {
            File dossier = new File(getCacheDir(), "photos");
            if (!dossier.exists() && !dossier.mkdirs()) return null;
            File f = File.createTempFile("fikisha_", extension, dossier);
            fichierCapture = f;
            Uri u = uriDe(f);
            i.putExtra(MediaStore.EXTRA_OUTPUT, u);
            i.setClipData(ClipData.newRawUri("", u));
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            return i;
        } catch (Exception e) {
            return null;
        }
    }

    private Uri uriDe(File f) {
        return FileProvider.getUriForFile(this, getPackageName() + ".fichiers", f);
    }

    /* ---------- Liens externes : téléphone, WhatsApp, cartes, navigateur ---------- */

    void ouvrirAilleurs(Uri u) {
        String schema = u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
        try {
            Intent i;
            if ("intent".equals(schema)) {
                i = Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME);
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                i.setComponent(null);
                i.setSelector(null);
                try {
                    startActivity(i);
                } catch (ActivityNotFoundException e) {
                    String repli = i.getStringExtra("browser_fallback_url");
                    if (repli != null) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(repli)));
                }
                return;
            }
            if ("tel".equals(schema)) i = new Intent(Intent.ACTION_DIAL, u);
            else if ("mailto".equals(schema) || "sms".equals(schema) || "smsto".equals(schema)) i = new Intent(Intent.ACTION_SENDTO, u);
            else i = new Intent(Intent.ACTION_VIEW, u);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.aucune_appli, Toast.LENGTH_SHORT).show();
        } catch (Exception ignore) {
        }
    }

    void partager(String texte) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, texte);
        try {
            startActivity(Intent.createChooser(i, getString(R.string.partager)));
        } catch (Exception ignore) {
        }
    }

    /* ---------- Voix (le moteur web d'Android n'a pas de synthèse vocale) ---------- */

    void parler(String texte, boolean urgent) {
        if (texte == null || texte.trim().isEmpty()) return;
        if (voix == null) {
            voix = new TextToSpeech(getApplicationContext(), etat -> {
                voixPrete = etat == TextToSpeech.SUCCESS;
                if (voixPrete) {
                    voix.setLanguage(Locale.FRENCH);
                    voix.speak(texte, TextToSpeech.QUEUE_FLUSH, null, "nat");
                }
            });
            return;
        }
        if (voixPrete) voix.speak(texte, urgent ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, "nat");
    }

    /* ---------- Position ---------- */

    private boolean aLaPosition() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /* ---------- Notifications ---------- */

    private SharedPreferences prefs() {
        return getSharedPreferences("fikisha", MODE_PRIVATE);
    }

    String etatNotifications() {
        boolean actives = NotificationManagerCompat.from(this).areNotificationsEnabled();
        if (Build.VERSION.SDK_INT < 33) return actives ? "granted" : "denied";
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return actives ? "granted" : "denied";
        }
        boolean dejaDemande = prefs().getBoolean("notif_demandee", false);
        if (!dejaDemande || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) return "default";
        return "denied";
    }

    void demanderNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && "default".equals(etatNotifications())) {
            prefs().edit().putBoolean("notif_demandee", true).apply();
            permissionNotifications.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            if ("denied".equals(etatNotifications())) ouvrirReglagesNotifications();
            repondreNotifications();
        }
    }

    private void ouvrirReglagesNotifications() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Exception ignore) {
        }
    }

    private void repondreNotifications() {
        String etat = etatNotifications();
        web.evaluateJavascript("window.__fikishaNotif && window.__fikishaNotif('" + etat + "')", null);
    }

    /* ---------- Cycle de vie ---------- */

    @Override
    protected void onStart() {
        super.onStart();
        auPremierPlan = true;
        Notifs.effacer(this);
    }

    @Override
    protected void onStop() {
        auPremierPlan = false;
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (voix != null) {
            voix.shutdown();
            voix = null;
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
