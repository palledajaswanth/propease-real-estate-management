package com.realestate.user.service;

import com.realestate.user.dto.UpdateProfileRequest;
import com.realestate.user.entity.UserProfile;
import com.realestate.user.exception.ApiException;
import com.realestate.user.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class UserServiceTest {

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec putUriSpec;

    @Mock
    private RestClient.RequestBodySpec putBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userProfileRepository, restClient);
        ReflectionTestUtils.setField(userService, "authServiceUrl", "http://auth-service");
        ReflectionTestUtils.setField(userService, "internalApiKey", "test-internal-key");
    }

    @Test
    void getById_notFound_throws404() {
        when(userProfileRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> userService.getById(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void updateMyProfile_agentUpdatesAgencyAndCity() {
        UserProfile existing = new UserProfile();
        existing.setId(2L);
        existing.setRole("AGENT");
        existing.setFullName("Old Name");

        when(userProfileRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setFullName("Ravi Kumar");
        req.setPhone("9876543210");
        req.setCity("Vijayawada");
        req.setAgencyName("Vijayawada Homes");

        UserProfile updated = userService.updateMyProfile(2L, req);
        assertEquals("Ravi Kumar", updated.getFullName());
        assertEquals("Vijayawada Homes", updated.getAgencyName());
    }

    @Test
    void updateUserStatus_adminSelfDisable_throwsBadRequest() {
        ApiException ex = assertThrows(ApiException.class, () -> userService.updateUserStatus(1L, 1L, false));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verifyNoInteractions(restClient);
    }

    @Test
    void updateUserStatus_syncsAuthServiceAndSaves() {
        UserProfile target = new UserProfile();
        target.setId(5L);
        target.setEnabled(true);

        when(userProfileRepository.findById(5L)).thenReturn(Optional.of(target));
        when(restClient.put()).thenReturn(putUriSpec);
        when(putUriSpec.uri(anyString())).thenReturn(putBodySpec);
        when(putBodySpec.header(anyString(), any(String[].class))).thenReturn(putBodySpec);
        when(putBodySpec.body(any(Map.class))).thenReturn(putBodySpec);
        when(putBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(ResponseEntity.ok().build());
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        UserProfile result = userService.updateUserStatus(5L, 1L, false);
        assertFalse(result.isEnabled());
        verify(userProfileRepository).save(target);
    }
}
