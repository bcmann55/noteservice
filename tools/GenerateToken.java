import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;

/**
 * Dev-only JWT generator (JDK only, no dependencies).
 * Usage: java tools/GenerateToken.java <team> <user> [privateKeyPath] [hoursValid, default 1]
 */
public class GenerateToken {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java tools/GenerateToken.java <team> <user> [privateKeyPath] [hoursValid]");
            System.exit(1);
        }
        String team = args[0];
        String user = args[1];
        Path keyPath = Path.of(args.length > 2 ? args[2] : "dev-keys/dev-private-key.pem");
        long hours = args.length > 3 ? Long.parseLong(args[3]) : 1;
        String issuer = System.getenv().getOrDefault("JWT_ISSUER", "https://notes.example.com/issuer");
        String audience = System.getenv().getOrDefault("JWT_AUDIENCE", "notes-service");

        long now = Instant.now().getEpochSecond();
        String header = "{\"alg\":\"RS256\",\"typ\":\"JWT\"}";
        String payload = "{\"iss\":\"" + issuer + "\",\"aud\":\"" + audience + "\",\"upn\":\"" + user + "\",\"sub\":\"" + user
                + "\",\"groups\":[\"user\"],\"team\":\"" + team + "\",\"iat\":" + now
                + ",\"exp\":" + (now + hours * 3600) + "}";

        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String signingInput = enc.encodeToString(header.getBytes(StandardCharsets.UTF_8)) + "."
                + enc.encodeToString(payload.getBytes(StandardCharsets.UTF_8));

        String pem = Files.readString(keyPath)
                .replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        var key = KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(key);
        sig.update(signingInput.getBytes(StandardCharsets.UTF_8));
        System.out.println(signingInput + "." + enc.encodeToString(sig.sign()));
    }
}
