package com.newtube.mobile.discord;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;
import android.webkit.WebSettings;

import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * ORVITUBE(discord): built-in Discord status session, encrypted sign-in token, and switches.
 * Uses the compiled-in {@link Presence} class directly (no external dex download).
 */
public final class DiscordAddon {
    private static final String TAG = "DiscordAddon";
    private static final String PREFS = "discord";
    private static final String KEY_ALIAS = "orvitube_discord";
    private static final String TOKEN = "token";
    private static final String NAME = "name";
    private static final String VIDEOS = "videos";
    private static final String MUSIC = "music";
    private static final String REFUSED = "refused";

    public static final Executor WORKER = Executors.newSingleThreadExecutor(r -> new Thread(r, TAG));
    private static String sAgent;

    private DiscordAddon() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean installed(Context context) {
        return true;
    }

    @Nullable
    static Class<?> entry(Context context) {
        return Presence.class;
    }

    /** Calls a static String method on {@link Presence} (tokenScript, userName, logout). */
    @Nullable
    public static String call(Context context, String method, Object... args) {
        try {
            Class<?>[] types = new Class<?>[args.length];
            java.util.Arrays.fill(types, String.class);
            Object result = Presence.class.getMethod(method, types).invoke(null, args);
            return result instanceof String ? (String) result : null;
        } catch (Exception | LinkageError e) {
            Log.e(TAG, method + " failed", e);
            return null;
        }
    }

    public static boolean signedIn(Context context) {
        return prefs(context).contains(TOKEN);
    }

    @Nullable
    public static String userName(Context context) {
        return prefs(context).getString(NAME, null);
    }

    /** Stores the token encrypted in Keystore and resolves the Discord account name. */
    public static void signIn(Context context, String token) {
        try {
            prefs(context).edit().putString(TOKEN, encrypt(token)).remove(REFUSED).apply();
            prefs(context).edit().putString(NAME, call(context, "userName", token, agent(context))).apply();
        } catch (Exception e) {
            Log.e(TAG, "could not store the token", e);
        }
        DiscordPresence.restart();
    }

    /** Revokes the token on Discord (best effort), then clears it locally. */
    public static void signOut(Context context) {
        String token = token(context);
        prefs(context).edit().remove(TOKEN).remove(NAME).remove(REFUSED).apply();
        DiscordPresence.restart();
        if (token != null) call(context, "logout", token, agent(context));
    }

    /** Discord ended this login: forget it locally so Settings prompts to sign in again. */
    static void refused(Context context, String token) {
        WORKER.execute(() -> {
            if (!token.equals(token(context))) return;
            prefs(context).edit().remove(TOKEN).remove(NAME).putBoolean(REFUSED, true).apply();
            DiscordPresence.restart();
        });
    }

    public static boolean wasRefused(Context context) {
        return prefs(context).getBoolean(REFUSED, false);
    }

    public static synchronized String agent(Context context) {
        if (sAgent == null) {
            sAgent = WebSettings.getDefaultUserAgent(context).replace("; wv", "")
                    .replaceAll("Version/\\d+(\\.\\d+)*\\s*", "").replace("  ", " ").trim();
        }
        return sAgent;
    }

    @Nullable
    static String token(Context context) {
        String stored = prefs(context).getString(TOKEN, null);
        if (stored == null) return null;
        try {
            byte[] data = Base64.decode(stored, Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, data, 0, 12));
            return new String(cipher.doFinal(data, 12, data.length - 12), StandardCharsets.UTF_8);
        } catch (Exception e) {
            Log.e(TAG, "could not read the token", e);
            prefs(context).edit().remove(TOKEN).remove(NAME).apply();
            return null;
        }
    }

    private static String encrypt(String token) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = cipher.getIV();
        byte[] sealed = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
        byte[] data = new byte[iv.length + sealed.length];
        System.arraycopy(iv, 0, data, 0, iv.length);
        System.arraycopy(sealed, 0, data, iv.length, sealed.length);
        return Base64.encodeToString(data, Base64.NO_WRAP);
    }

    private static SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(KEY_ALIAS)) return ((KeyStore.SecretKeyEntry) store.getEntry(KEY_ALIAS, null)).getSecretKey();
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    public static boolean videos(Context context) {
        return prefs(context).getBoolean(VIDEOS, true);
    }

    public static void setVideos(Context context, boolean on) {
        prefs(context).edit().putBoolean(VIDEOS, on).apply();
        DiscordPresence.refresh();
    }

    public static boolean music(Context context) {
        return prefs(context).getBoolean(MUSIC, true);
    }

    public static void setMusic(Context context, boolean on) {
        prefs(context).edit().putBoolean(MUSIC, on).apply();
        DiscordPresence.refresh();
    }
}
