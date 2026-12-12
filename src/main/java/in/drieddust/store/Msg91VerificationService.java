package in.drieddust.store;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class Msg91VerificationService {
    private static final String VERIFY_ACCESS_TOKEN_PATH = "/api/v5/widget/verifyAccessToken";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9\\s().-]+$");
    private static final String[] IDENTIFIER_FIELDS = {
            "identifier", "email", "mobile", "phone", "mobile_number", "mobileNumber",
            "mobile_no", "mobileNo", "phone_number", "phoneNumber", "phone_no", "phoneNo", "number"
    };

    private final RestClient restClient;
    private final String authkey;

    public Msg91VerificationService(RestClient.Builder builder,
                                    @Value("${msg91.authkey:}") String authkey) {
        this.restClient = builder.baseUrl("https://control.msg91.com").build();
        this.authkey = authkey;
    }

    public VerifiedIdentifier verify(String accessToken) {
        if (authkey.isBlank()) {
            throw new Msg91UpstreamException("MSG91 verification is not configured on the server.");
        }

        JsonNode response;
        try {
            response = restClient.post()
                    .uri(VERIFY_ACCESS_TOKEN_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("authkey", authkey, "access-token", accessToken))
                    .retrieve()
                    .onStatus(status -> status.isError(),
                            (request, result) -> {
                                throw new Msg91UpstreamException("MSG91 could not verify the access token.");
                            })
                    .body(JsonNode.class);
        } catch (Msg91UpstreamException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new Msg91UpstreamException("MSG91 verification is temporarily unavailable.", exception);
        }

        if (response == null) {
            throw new Msg91UpstreamException("MSG91 returned an empty verification response.");
        }
        if (!"success".equalsIgnoreCase(response.path("type").asText())) {
            throw new InvalidMsg91TokenException();
        }

        String identity = findIdentifier(response);
        VerifiedIdentifier verified = normalize(identity);
        if (verified == null) {
            throw new Msg91UpstreamException("MSG91 verified the token but did not return an email or mobile number.");
        }
        return verified;
    }

    private String findIdentifier(JsonNode node) {
        for (String field : IDENTIFIER_FIELDS) {
            JsonNode value = node.get(field);
            if (value != null && value.isValueNode()) {
                String candidate = normalizeCandidate(value.asText());
                if (candidate != null) return candidate;
            }
        }
        if (node.isContainerNode()) {
            Iterator<JsonNode> children = node.elements();
            while (children.hasNext()) {
                String candidate = findIdentifier(children.next());
                if (candidate != null) return candidate;
            }
        } else if (node.isTextual()) {
            return normalizeCandidate(node.asText());
        }
        return null;
    }

    private String normalizeCandidate(String candidate) {
        String value = candidate.trim();
        if (EMAIL_PATTERN.matcher(value).matches() && value.length() <= 254) {
            return value.toLowerCase(Locale.ROOT);
        }
        if (!PHONE_PATTERN.matcher(value).matches()) return null;
        String digits = value.replaceAll("[^0-9]", "");
        return digits.length() >= 8 && digits.length() <= 15 ? digits : null;
    }

    private VerifiedIdentifier normalize(String identity) {
        if (identity == null) return null;
        if (identity.contains("@")) return new VerifiedIdentifier(identity, identity, null);
        return new VerifiedIdentifier("phone:" + identity, null, identity);
    }
}

record VerifiedIdentifier(String loginIdentifier, String email, String phoneNumber) {}

class InvalidMsg91TokenException extends RuntimeException {
    InvalidMsg91TokenException() {
        super("MSG91 did not accept the OTP access token.");
    }
}

class Msg91UpstreamException extends RuntimeException {
    Msg91UpstreamException(String message) {
        super(message);
    }

    Msg91UpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
