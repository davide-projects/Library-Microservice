package com.microservice.securityaudit;

import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MongoSecurityAuditRecorderTest {

    @Test
    void recordsSuccessfulLoginWithoutCredentialsOrTokens() {
        MongoOperations mongoOperations = mock(MongoOperations.class);
        MongoSecurityAuditRecorder recorder = new MongoSecurityAuditRecorder(mongoOperations);

        recorder.recordLoginSucceeded("reader", 7);

        var event = org.mockito.ArgumentCaptor.forClass(SecurityAuditEvent.class);
        verify(mongoOperations).insert(event.capture());
        assertThat(event.getValue().eventType()).isEqualTo("LOGIN_SUCCESS");
        assertThat(event.getValue().username()).isEqualTo("reader");
        assertThat(event.getValue().userId()).isEqualTo(7);
        assertThat(event.getValue().occurredAt()).isNotNull();
        assertThat(event.getValue().requestPath()).isEqualTo("/auth/login");
    }

    @Test
    void recordsFailedLoginWithoutUserId() {
        MongoOperations mongoOperations = mock(MongoOperations.class);
        MongoSecurityAuditRecorder recorder = new MongoSecurityAuditRecorder(mongoOperations);

        recorder.recordLoginFailed("unknown");

        var event = org.mockito.ArgumentCaptor.forClass(SecurityAuditEvent.class);
        verify(mongoOperations).insert(event.capture());
        assertThat(event.getValue().eventType()).isEqualTo("LOGIN_FAILURE");
        assertThat(event.getValue().username()).isEqualTo("unknown");
        assertThat(event.getValue().userId()).isNull();
    }

    @Test
    void recordsDeniedAccessWithRequestContext() {
        MongoOperations mongoOperations = mock(MongoOperations.class);
        MongoSecurityAuditRecorder recorder = new MongoSecurityAuditRecorder(mongoOperations);

        recorder.recordAccessDenied("reader", "/book/3", "DELETE");

        var event = org.mockito.ArgumentCaptor.forClass(SecurityAuditEvent.class);
        verify(mongoOperations).insert(event.capture());
        assertThat(event.getValue().eventType()).isEqualTo("ACCESS_DENIED");
        assertThat(event.getValue().username()).isEqualTo("reader");
        assertThat(event.getValue().requestPath()).isEqualTo("/book/3");
        assertThat(event.getValue().httpMethod()).isEqualTo("DELETE");
    }

}
