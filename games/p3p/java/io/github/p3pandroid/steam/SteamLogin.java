package io.github.p3pandroid.steam;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;

/**
 * Signs in with the account's name and password, once, for a refresh token: the only thing that is kept. The password
 * goes out encrypted with the RSA key Steam gives for it, and is wiped as soon as that is done.
 */
public final class SteamLogin {
    /** The screen. All of it is called on the thread that runs login(). */
    public interface Prompt {
        /** Steam Guard: a code (by e-mail or from the app), an approval in the Steam app, or either of the two. */
        void onGuard(boolean code, boolean byEmail, boolean approval);

        void onWrongCode();

        /** The code typed since the last call; null when there is none. */
        String takeCode();

        boolean cancelled();
    }

    public static final class Result {
        public final String account, refreshToken;
        public final long steamId;

        Result(String account, String refreshToken, long steamId) {
            this.account = account;
            this.refreshToken = refreshToken;
            this.steamId = steamId;
        }
    }

    /** Steam said no; `result` is its EResult. */
    public static final class Refused extends IOException {
        public final int result;

        Refused(int result) {
            super("Steam result " + result);
            this.result = result;
        }
    }

    public static final int INVALID_PASSWORD = 5, EXPIRED = 27, RATE_LIMIT = 84, THROTTLED = 87;
    private static final int DUPLICATE_REQUEST = 29, WRONG_EMAIL_CODE = 65, WRONG_APP_CODE = 88;
    // EAuthSessionGuardType
    private static final int NONE = 1, EMAIL_CODE = 2, DEVICE_CODE = 3, DEVICE_CONFIRMATION = 4, EMAIL_CONFIRMATION = 5;
    static final int OS_ANDROID = -500;  // EOSType.AndroidUnknown

    private static final SteamConnection.Listener NOBODY = new SteamConnection.Listener() {
        @Override
        public void onMessage(SteamConnection from, SteamConnection.Packet p) {}

        @Override
        public void onClosed(SteamConnection from) {}
    };

    private SteamLogin() {}

    /** Blocks until Steam gives the token; null when the player cancelled. Wipes `password`. */
    public static Result login(String account, char[] password, String device, Prompt prompt) throws IOException {
        SteamConnection c = null;
        try {
            c = SteamConnection.open(NOBODY);
            Proto.Message key = call(c, "GetPasswordRSAPublicKey", new Proto.Writer().string(1, account));
            String encrypted = encrypt(password, key.string(1), key.string(2));
            Proto.Writer details = new Proto.Writer().string(1, device).varint(2, 1 /* SteamClient */).varint(3, OS_ANDROID);
            Proto.Message begun = call(c, "BeginAuthSessionViaCredentials", new Proto.Writer().string(2, account)
                    .string(3, encrypted).varint(4, key.number(3, 0)).varint(7, 1 /* persistent */).string(8, "Client")
                    .message(9, details));
            Arrays.fill(password, '\0');
            Attempt a = new Attempt(account, begun, prompt);
            // Approving means leaving for the Steam app, and Android may cut this app's connection meanwhile: the attempt
            // lives on at Steam, so it is taken up again on a new connection.
            for (int tries = 0; ; tries++) {
                try {
                    if (c == null) c = SteamConnection.open(NOBODY);
                    return a.await(c);
                } catch (Refused e) {
                    throw e;
                } catch (IOException e) {
                    if (tries == 10 || prompt.cancelled()) throw e;
                    if (c != null) c.close();
                    c = null;
                    Thread.sleep(2000);
                }
            }
        } catch (InterruptedException e) {
            return null;
        } finally {
            Arrays.fill(password, '\0');
            if (c != null) c.close();
        }
    }

    /** A sign-in Steam has accepted the password of, waiting for Steam Guard. */
    private static final class Attempt {
        final String account;
        final Prompt prompt;
        final long steamId, interval;
        final byte[] request;
        final int codeType;
        long client;

        Attempt(String account, Proto.Message begun, Prompt prompt) throws IOException {
            this.account = account;
            this.prompt = prompt;
            client = begun.number(1, 0);
            request = begun.bytes(2);
            interval = (long) (Math.max(1f, Math.min(30f, begun.real(3, 5f))) * 1000);
            steamId = begun.number(5, 0);
            boolean none = false, approval = false;
            int code = 0;
            for (Proto.Message m : begun.messages(4)) {
                int type = m.integer(1, 0);
                if (type == NONE) none = true;
                else if (type == DEVICE_CONFIRMATION || type == EMAIL_CONFIRMATION) approval = true;
                else if (type == DEVICE_CODE || (type == EMAIL_CODE && code == 0)) code = type;
            }
            codeType = code;
            if (!none && !approval && code == 0) throw new Refused(SteamConnection.FAIL);
            if (!none) prompt.onGuard(code != 0, code == EMAIL_CODE, approval);
        }

        Result await(SteamConnection c) throws IOException, InterruptedException {
            long nextPoll = 0;
            while (!prompt.cancelled()) {
                String code = codeType == 0 ? null : prompt.takeCode();
                if (code != null) {
                    int r = c.call("Authentication.UpdateAuthSessionWithSteamGuardCode#1", new Proto.Writer()
                            .varint(1, client).fixed64(2, steamId).string(3, code).varint(4, codeType)).result();
                    if (r == WRONG_EMAIL_CODE || r == WRONG_APP_CODE) prompt.onWrongCode();
                    else if (r != SteamConnection.OK && r != DUPLICATE_REQUEST) throw new Refused(r);
                    nextPoll = 0;
                }
                if (nextPoll == 0 || System.nanoTime() / 1000000L >= nextPoll) {
                    Proto.Message m = SteamLogin.call(c, "PollAuthSessionStatus",
                            new Proto.Writer().varint(1, client).bytes(2, request));
                    String token = m.string(3), name = m.string(6);
                    if (!token.isEmpty()) return new Result(name.isEmpty() ? account : name, token, steamId);
                    if (m.number(1, 0) != 0) client = m.number(1, 0);
                    nextPoll = System.nanoTime() / 1000000L + interval;
                }
                Thread.sleep(200);
            }
            return null;
        }
    }

    private static Proto.Message call(SteamConnection c, String method, Proto.Writer body) throws IOException {
        SteamConnection.Packet p = c.call("Authentication." + method + "#1", body);
        if (p.result() != SteamConnection.OK) throw new Refused(p.result());
        return p.body();
    }

    static String encrypt(char[] password, String modulus, String exponent) throws IOException {
        ByteBuffer utf8 = StandardCharsets.UTF_8.encode(CharBuffer.wrap(password));
        byte[] plain = new byte[utf8.remaining()];
        utf8.get(plain);
        Arrays.fill(utf8.array(), (byte) 0);
        try {
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(
                    new RSAPublicKeySpec(new BigInteger(modulus, 16), new BigInteger(exponent, 16)));
            Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            rsa.init(Cipher.ENCRYPT_MODE, key);
            return Base64.getEncoder().encodeToString(rsa.doFinal(plain));
        } catch (GeneralSecurityException | NumberFormatException e) {
            throw new IOException("the password could not be encrypted");
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }
}
