package in.drieddust.store;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class Msg91VerificationServiceTest {
    @Test
    void verifiesAccessTokenServerSideAndReturnsTheVerifiedPhone() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://control.msg91.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        Msg91VerificationService verifier = new Msg91VerificationService(builder, "server-only-authkey");
        server.expect(requestTo("https://control.msg91.com/api/v5/widget/verifyAccessToken"))
                .andExpect(method(POST))
                .andExpect(content().json("""
                        {"authkey":"server-only-authkey","access-token":"widget.jwt.token"}
                        """))
                .andRespond(withSuccess("""
                        {"type":"success","message":{"mobile":"919876543210"}}
                        """, MediaType.APPLICATION_JSON));

        VerifiedIdentifier identity = verifier.verify("widget.jwt.token");

        assertEquals("phone:919876543210", identity.loginIdentifier());
        assertEquals("919876543210", identity.phoneNumber());
        assertEquals(null, identity.email());
        server.verify();
    }

    @Test
    void rejectsTokensMsg91DoesNotAccept() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://control.msg91.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        Msg91VerificationService verifier = new Msg91VerificationService(builder, "server-only-authkey");
        server.expect(requestTo("https://control.msg91.com/api/v5/widget/verifyAccessToken"))
                .andRespond(withSuccess("""
                        {"type":"error","message":"invalid access token"}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(InvalidMsg91TokenException.class, () -> verifier.verify("invalid.token.value"));
        server.verify();
    }

    @Test
    void refusesToCallMsg91WhenTheServerAuthkeyIsMissing() {
        Msg91VerificationService verifier = new Msg91VerificationService(
                RestClient.builder().baseUrl("https://control.msg91.com"), "");

        assertThrows(Msg91UpstreamException.class, () -> verifier.verify("widget.jwt.token"));
    }
}
