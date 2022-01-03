package com.example.starter;

import com.google.crypto.tink.subtle.AesGcmJce;
import com.google.crypto.tink.subtle.Base64;
import com.google.crypto.tink.subtle.EllipticCurves;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class Crypto {

  private static final ECPrivateKey PRIVATE_KEY = loadPrivateKey();

  /**
   * @param request an unveiling request, as sent from the JavaScript client.
   * @return a base64 encoded, aes-encrypted, Json array of the unveiled items.
   */
  public static String unveil(UnveilRequest request) {
    try {
      return unveil0(request);
    } catch (GeneralSecurityException e) {
      throw new RuntimeException(e);
    }
  }

  private static String unveil0(UnveilRequest request) throws GeneralSecurityException {
    byte[] unveiledJsonArrayBytes = unveiledJsonArrayBytes(request.getItemsToUnveil());
    byte[] key = ecdhSharedSecret(request);
    byte[] encrypted = new AesGcmJce(key)
      .encrypt(unveiledJsonArrayBytes, null);

    return Base64.encode(encrypted);
  }

  private static byte[] ecdhSharedSecret(UnveilRequest request) throws GeneralSecurityException {
    byte[] clientsPublicKeyBytes = Base64.decode(request.getClientPublicKeyBase64());
    ECPublicKey clientsPublicKey = EllipticCurves.getEcPublicKey(clientsPublicKeyBytes);
    byte[] sharedSecret = EllipticCurves.computeSharedSecret(PRIVATE_KEY, clientsPublicKey);
    // AES requires 256 bits (=32 bytes) while curve P-384 gives 384 bits (=48 bytes), so we take the first 32bytes
    // this is how WebCrypto does it.
    return Arrays.copyOf(sharedSecret, 32);
  }

  private static byte[] unveiledJsonArrayBytes(List<String> request) {
    return request.stream()
      .map(Crypto::unveilTokenWithSecretKey)
      .map(s -> String.format("\"%s\"", s))
      .collect(Collectors.joining(",", "[", "]"))
      .getBytes(StandardCharsets.UTF_8);
  }

  private static String unveilTokenWithSecretKey(String token) {
    // super doper secret decryption aka reversed string.

    int i, len = token.length();
    StringBuilder dest = new StringBuilder(len);

    for (i = (len - 1); i >= 0; i--) {
      dest.append(token.charAt(i));
    }

    return dest.toString();
  }

  private static ECPrivateKey loadPrivateKey() {
    // in real life, you will load it from a file or something.
    //  openssl pkcs8 -topk8 -inform PEM -outform PEM -in priv-key.pem -out priv-key-pkcs8.pem -nocrypt
    String privateKeyPem =
      "-----BEGIN PRIVATE KEY-----" +
        "MIG2AgEAMBAGByqGSM49AgEGBSuBBAAiBIGeMIGbAgEBBDD91FaB7EmS8ziCoM1E" +
        "Ig4rVEg/WyNciY6XnORbZXUol5LYqvcapARzPCfAuQRMsoShZANiAATuGS3MyXI5" +
        "RLpQPS8+ClJEk5IcgXzek5bKsZuEtyZYlqM3KSK20W3DP+msC5gqS10wLNENRyZx" +
        "puarxDCQc06gzsR7c04TuXR9h0WtbAlC8Y+GgEFwJtFq6T/b73PirDY=" +
        "-----END PRIVATE KEY-----" +
        "";

    byte[] bytes = Base64.decode(
      privateKeyPem.replace("-----BEGIN PRIVATE KEY-----", "").replace(
        "-----END PRIVATE KEY-----", ""));
    try {
      return EllipticCurves.getEcPrivateKey(bytes);
    } catch (GeneralSecurityException e) {
      throw new RuntimeException(e);
    }
  }

}
