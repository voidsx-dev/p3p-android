package io.github.p3pandroid.steam;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * The Steam switch and account, in the app's own storage (files/steam.properties), never in the shared data folder. The
 * refresh token is encrypted with a key that stays in the Android Keystore. A plain file and not SharedPreferences: the
 * launcher and the game are two processes, and each must see what the other wrote.
 */
public final class Account implements SteamSession.Store {
    private static final String TAG = "p3p", KEY = "steam_token", STORE = "AndroidKeyStore";

    private final File file, queue;

    public Account(Context c) {
        file = new File(c.getFilesDir(), "steam.properties");
        queue = new File(c.getFilesDir(), "steam-queue.properties");
    }

    private Properties load() { return load(file); }

    private boolean save(Properties p) { return save(file, p); }

    private synchronized Properties load(File file) {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException ignored) {  // none yet
        }
        return p;
    }

    // Written aside and renamed: the other process never reads half a file.
    private synchronized boolean save(File file, Properties p) {
        File next = new File(file.getPath() + ".new");
        try (OutputStream out = new FileOutputStream(next)) {
            p.store(out, null);
        } catch (IOException e) {
            return false;
        }
        return next.renameTo(file);
    }

    private boolean put(String key, String value) {
        Properties p = load();
        p.setProperty(key, value);
        return save(p);
    }

    public boolean enabled() { return "1".equals(load().getProperty("enabled")); }

    public void enable(boolean on) { put("enabled", on ? "1" : "0"); }

    public boolean loggedIn() { return load().getProperty("token") != null; }

    /** Steam refused the token the last time: a new log in is needed. */
    public boolean expired() { return "1".equals(load().getProperty("rejected")); }

    @Override
    public String account() { return load().getProperty("account", ""); }

    public boolean logIn(SteamLogin.Result r) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key(true));
            byte[] text = c.doFinal(r.refreshToken.getBytes(StandardCharsets.UTF_8));
            Properties p = load();
            p.setProperty("account", r.account);
            p.setProperty("steamid", Long.toUnsignedString(r.steamId));
            p.setProperty("iv", Base64.getEncoder().encodeToString(c.getIV()));
            p.setProperty("token", Base64.getEncoder().encodeToString(text));
            p.remove("rejected");
            return save(p);
        } catch (Exception e) {  // the Keystore of some phones also throws unchecked ones
            log("steam: the token could not be stored: " + e.getClass().getSimpleName());
            return false;
        }
    }

    public void logOut() {
        Properties p = load();
        for (String k : new String[] {"account", "steamid", "iv", "token", "rejected", "achievements"}) p.remove(k);
        save(p);
        try {
            KeyStore ks = KeyStore.getInstance(STORE);
            ks.load(null);
            ks.deleteEntry(KEY);
        } catch (Exception ignored) {  // the token is gone already
        }
    }

    @Override
    public String token() {
        Properties p = load();
        String iv = p.getProperty("iv"), token = p.getProperty("token");
        if (iv == null || token == null || "1".equals(p.getProperty("rejected"))) return null;
        try {
            SecretKey k = key(false);
            if (k == null) throw new GeneralSecurityException("no key");
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, k, new GCMParameterSpec(128, Base64.getDecoder().decode(iv)));
            return new String(c.doFinal(Base64.getDecoder().decode(token)), StandardCharsets.UTF_8);
        } catch (Exception e) {  // e.g. files moved to another phone, whose Keystore has no such key
            log("steam: the token could not be read: " + e.getClass().getSimpleName());
            rejected();
            return null;
        }
    }

    private static SecretKey key(boolean create) throws GeneralSecurityException, IOException {
        KeyStore ks = KeyStore.getInstance(STORE);
        ks.load(null);
        SecretKey k = (SecretKey) ks.getKey(KEY, null);
        if (k != null || !create) return k;
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE);
        g.init(new KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return g.generateKey();
    }

    @Override
    public void rejected() { put("rejected", "1"); }

    // A random number of this installation, made once: nothing of the phone's own identifiers goes to Steam.
    private byte[] install() {
        String s = load().getProperty("install");
        if (s != null) return Base64.getDecoder().decode(s);
        byte[] id = new byte[16];
        new SecureRandom().nextBytes(id);
        put("install", Base64.getEncoder().encodeToString(id));
        return id;
    }

    @Override
    public int loginId() { return Arrays.hashCode(install()) | 1; }

    /** Steam's "machine id": a binary KeyValues object with three hashes. */
    @Override
    public byte[] machineId() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            byte[] id = install();
            out.write(0);
            out.write("MessageObject\0".getBytes(StandardCharsets.US_ASCII));
            for (String name : new String[] {"BB3", "FF2", "3B3"}) {
                MessageDigest sha = MessageDigest.getInstance("SHA-1");
                sha.update(name.getBytes(StandardCharsets.US_ASCII));
                StringBuilder hex = new StringBuilder();
                for (byte b : sha.digest(id)) hex.append(String.format("%02x", b & 0xFF));
                out.write(1);
                out.write((name + "\0" + hex + "\0").getBytes(StandardCharsets.US_ASCII));
            }
            out.write(8);
            out.write(8);
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
        return out.toByteArray();
    }

    /** How many achievements the player had the last time they were looked at ("5/36"); null: never. */
    public String achievements() { return load().getProperty("achievements"); }

    public void countAchievements(int unlocked, int all) { put("achievements", unlocked + "/" + all); }

    // Earned and not on Steam yet: a file of its own, that only the game writes. Each belongs to the account that earned
    // it, and waits for that one if another logs in.
    private String queuePrefix() { return load().getProperty("steamid", "") + "/"; }

    @Override
    public synchronized List<String> queued() {
        List<String> out = new ArrayList<>();
        String prefix = queuePrefix();
        for (String k : load(queue).stringPropertyNames()) if (k.startsWith(prefix)) out.add(k.substring(prefix.length()));
        Collections.sort(out);
        return out;
    }

    @Override
    public synchronized void queue(String api) {
        Properties p = load(queue);
        p.setProperty(queuePrefix() + api, "1");
        if (!save(queue, p)) log("steam: " + api + " could not be written down");
    }

    @Override
    public synchronized void unqueue(String api) {
        Properties p = load(queue);
        if (p.remove(queuePrefix() + api) != null) save(queue, p);
    }

    @Override
    public void log(String line) { Log.i(TAG, line); }
}
