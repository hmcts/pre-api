package uk.gov.hmcts.reform.preapi.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.reform.preapi.controllers.params.TestingSupportRoles;
import uk.gov.hmcts.reform.preapi.dto.CreateAppAccessDTO;
import uk.gov.hmcts.reform.preapi.dto.CreateCourtDTO;
import uk.gov.hmcts.reform.preapi.dto.CreateInviteDTO;
import uk.gov.hmcts.reform.preapi.dto.CreatePortalAccessDTO;
import uk.gov.hmcts.reform.preapi.dto.CreateUserDTO;
import uk.gov.hmcts.reform.preapi.dto.PortalAccessDTO;
import uk.gov.hmcts.reform.preapi.dto.UserDTO;
import uk.gov.hmcts.reform.preapi.enums.AccessStatus;
import uk.gov.hmcts.reform.preapi.util.FunctionalTestBase;

import java.util.Set;
import java.util.UUID;

import static java.lang.String.format;
import static org.assertj.core.api.Assertions.assertThat;

class UserControllerFT extends FunctionalTestBase {
    @DisplayName("Scenario: Create/update a user")
    @Test
    void shouldCreateUser() throws JsonProcessingException {
        var dto = createUserDto();

        var createResponse = putUser(dto);
        assertResponseCode(createResponse, 201);
        assertThat(createResponse.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto.getId());
        assertPutResponseMatchesDto(dto);

        dto.setFirstName("Updated First Name");
        var updateResponse = putUser(dto);
        assertResponseCode(updateResponse, 204);
        assertThat(updateResponse.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto.getId());
        assertPutResponseMatchesDto(dto);
    }

    @DisplayName("Scenario: Create/update user as 'Super User' role")
    @Test
    void shouldCreateUserAsSuperUser() throws JsonProcessingException {
        var dto = createUserDto();

        var createResponse = putUser(dto, TestingSupportRoles.SUPER_USER);
        assertResponseCode(createResponse, 201);
        assertThat(createResponse.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto.getId());
        assertPutResponseMatchesDto(dto);

        dto.setFirstName("Updated First Name");
        var updateResponse = putUser(dto, TestingSupportRoles.SUPER_USER);
        assertResponseCode(updateResponse, 204);
        assertThat(updateResponse.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto.getId());
        assertPutResponseMatchesDto(dto);
    }

    @DisplayName("Scenario: Create/update user as 'Level 1' role")
    @Test
    void shouldCreateUserAsLevel1() throws JsonProcessingException {
        var dto = createUserDto();

        var createResponse = putUser(dto, TestingSupportRoles.LEVEL_1);
        assertResponseCode(createResponse, 201);
        assertThat(createResponse.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto.getId());
        assertPutResponseMatchesDto(dto);

        dto.setFirstName("Updated First Name");
        var updateResponse = putUser(dto, TestingSupportRoles.LEVEL_1);
        assertResponseCode(updateResponse, 204);
        assertThat(updateResponse.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto.getId());
        assertPutResponseMatchesDto(dto);
    }

    @ParameterizedTest
    @DisplayName("Scenario: Put user as non-admin")
    @EnumSource(value = TestingSupportRoles.class, names = {"SUPER_USER", "LEVEL_1"}, mode = EnumSource.Mode.EXCLUDE)
    void shouldFailToCreateUserAsNonAdmin(TestingSupportRoles role) throws JsonProcessingException {
        CreateUserDTO dto = createUserDto();
        Response createResponse = putUser(dto, role);

        assertResponseCode(createResponse, 403);
    }

    @Test
    @DisplayName("Should allow only ROLE_SUPER_USER to reset app access IDs for any user")
    void superUserCanResetAppAccessIDs() {

        assertResponseCode(
            doPutRequest(
                "/users/reset-app-access-ids/" + UUID.randomUUID(),
                TestingSupportRoles.LEVEL_1
            ), 403
        );

        assertResponseCode(
            doPutRequest(
                "/users/reset-app-access-ids/" + UUID.randomUUID(),
                TestingSupportRoles.SUPER_USER
            ), 200
        );

    }


    @Test
    @DisplayName("Scenario: Unregistered portal user is changed to active")
    void shouldUpdateStatusWhenActivatingUnregisteredPortalUser() throws JsonProcessingException {
        // create and invite a user
        CreateUserDTO createUserDto = createUserDto();
        CreateInviteDTO inviteDto = createInviteDto(createUserDto.getId(), createUserDto.getFirstName(),
            createUserDto.getLastName(), createUserDto.getEmail());
        Response putInviteResponse = putInvite(inviteDto);
        assertResponseCode(putInviteResponse, 201);

        // check portal access
        UserDTO userDto1 = getUserById(inviteDto.getUserId());
        assertThat(userDto1.getPortalAccess()).isNotEmpty();
        PortalAccessDTO portalAccessDto1 = userDto1.getPortalAccess().getFirst();
        assertThat(portalAccessDto1.getId()).isNotNull();
        assertThat(portalAccessDto1.getRegisteredAt()).isNull();
        assertThat(portalAccessDto1.getStatus()).isEqualTo(AccessStatus.INVITATION_SENT);

        // update portal access to active
        CreatePortalAccessDTO updatedPortalAccess = new CreatePortalAccessDTO(portalAccessDto1);
        updatedPortalAccess.setStatus(AccessStatus.ACTIVE);
        createUserDto.setPortalAccess(Set.of(updatedPortalAccess));
        Response putUser2 = putUser(createUserDto, TestingSupportRoles.SUPER_USER);
        assertResponseCode(putUser2, 204);

        // check status set to invitation sent
        UserDTO userDto2 = getUserById(createUserDto.getId());
        assertThat(userDto2.getPortalAccess()).isNotEmpty();
        PortalAccessDTO portalAccessDto2 = userDto2.getPortalAccess().getFirst();
        assertThat(portalAccessDto2.getId()).isEqualTo(portalAccessDto1.getId());
        assertThat(portalAccessDto2.getRegisteredAt()).isNull();
        assertThat(portalAccessDto2.getStatus()).isEqualTo(AccessStatus.INVITATION_SENT);
    }

    @Test
    @DisplayName("Scenario: Registered portal user is changed to active")
    void shouldUpdateStatusWhenActivatingRegisteredPortalUser() throws JsonProcessingException {
        // create and invite a user
        CreateUserDTO createUserDto = createUserDto();
        CreateInviteDTO inviteDto = createInviteDto(createUserDto.getId(), createUserDto.getFirstName(),
            createUserDto.getLastName(), createUserDto.getEmail());
        Response putInviteResponse = putInvite(inviteDto);
        assertResponseCode(putInviteResponse, 201);

        // register the user
        Response redeemResponse = postRedeem(createUserDto.getEmail());
        assertResponseCode(redeemResponse, 204);

        // check portal access
        UserDTO userDto1 = getUserById(createUserDto.getId());
        assertThat(userDto1.getPortalAccess()).isNotEmpty();
        PortalAccessDTO portalAccessDto1 = userDto1.getPortalAccess().getFirst();
        assertThat(portalAccessDto1.getId()).isNotNull();
        assertThat(portalAccessDto1.getRegisteredAt()).isNotNull();
        assertThat(portalAccessDto1.getStatus()).isEqualTo(AccessStatus.ACTIVE);

        // update portal access to active
        CreatePortalAccessDTO updatedPortalAccess = new CreatePortalAccessDTO(portalAccessDto1);
        updatedPortalAccess.setStatus(AccessStatus.ACTIVE);
        createUserDto.setPortalAccess(Set.of(updatedPortalAccess));
        Response putUser2 = putUser(createUserDto, TestingSupportRoles.SUPER_USER);
        assertResponseCode(putUser2, 204);

        // check status set to active
        UserDTO userDto2 = getUserById(createUserDto.getId());
        assertThat(userDto2.getPortalAccess()).isNotEmpty();
        PortalAccessDTO portalAccessDto2 = userDto2.getPortalAccess().getFirst();
        assertThat(portalAccessDto2.getId()).isEqualTo(portalAccessDto1.getId());
        assertThat(portalAccessDto2.getRegisteredAt()).isAfterOrEqualTo(portalAccessDto1.getRegisteredAt());
        assertThat(portalAccessDto2.getStatus()).isEqualTo(AccessStatus.ACTIVE);
    }

    @DisplayName("Scenario: Duplicate email address should fail")
    @Test
    void shouldFailCreateUserWithDuplicateEmail() throws JsonProcessingException {
        var dto1 = createUserDto();
        var putResponse1 = putUser(dto1);
        assertResponseCode(putResponse1, 201);
        assertThat(putResponse1.header(LOCATION_HEADER)).isEqualTo(testUrl + USERS_ENDPOINT + "/" + dto1.getId());
        assertPutResponseMatchesDto(dto1);

        var dto2 = createUserDto();
        dto2.setEmail(dto1.getEmail());
        var putResponse2 = putUser(dto2);
        assertResponseCode(putResponse2, 409);
        assertThat(putResponse2.getBody().jsonPath().getString("message"))
            .isEqualTo("Conflict: User with email: " + dto2.getEmail() + " already exists");
    }

    @DisplayName("Scenario: Restore a user")
    @Test
    void shouldRestoreUser() throws JsonProcessingException {
        var dto = createUserDto();
        var createResponse = putUser(dto);
        assertResponseCode(createResponse, 201);
        assertUserExists(dto.getId(), true);

        var deleteResponse = doDeleteRequest(USERS_ENDPOINT + "/" + dto.getId(), TestingSupportRoles.SUPER_USER);
        assertResponseCode(deleteResponse, 200);
        assertUserExists(dto.getId(), false);

        var undeleteResponse =
            doPostRequest(USERS_ENDPOINT + "/" + dto.getId() + "/undelete", TestingSupportRoles.SUPER_USER);
        assertResponseCode(undeleteResponse, 200);
        assertUserExists(dto.getId(), true);
    }

    @DisplayName("Scenario: Get list of not-deleted users")
    @Test
    void shouldGetListOfNotDeletedUsers() throws JsonProcessingException {
        CreateUserDTO notDeletedUser = createUserDto();
        Response createResponse = putUser(notDeletedUser);
        assertResponseCode(createResponse, 201);
        assertUserExists(notDeletedUser.getId(), true);

        CreateUserDTO deletedUser = createUserDto();
        Response createResponse2 = putUser(deletedUser);
        assertResponseCode(createResponse2, 201);
        assertUserExists(deletedUser.getId(), true);

        Response deleteResponse = doDeleteRequest(USERS_ENDPOINT + "/" + deletedUser.getId(),
                                                  TestingSupportRoles.SUPER_USER);
        assertResponseCode(deleteResponse, 200);
        assertUserExists(deletedUser.getId(), false);

        Response getUserListResponse = doGetRequest(USERS_ENDPOINT + "/all-users-list",
                                                    TestingSupportRoles.LEVEL_2);

        assertResponseCode( getUserListResponse, 200);
        assertThat(getUserListResponse.body().jsonPath().getMap("$"))
            .containsEntry(notDeletedUser.getId().toString(),
                           notDeletedUser.getFirstName() + " " + notDeletedUser.getLastName())
            .doesNotContainKey(deletedUser.getId().toString());

    }

    @DisplayName("Get user by email (ignore case)")
    @Test
    void userByEmailIgnoreCase() throws JsonProcessingException {
        // Check matches when db has a value with capitalized email
        var user1 = createUserDto();
        user1.setEmail(user1.getEmail().toUpperCase());

        var putResponse = putUser(user1);
        assertResponseCode(putResponse, 201);
        assertUserExists(user1.getId(), true);

        user1.setEmail(user1.getEmail().toLowerCase());
        var getResponse1 = doGetRequest(USERS_ENDPOINT + "/by-email/" + user1.getEmail().toLowerCase(), null);
        assertResponseCode(getResponse1, 200);
        assertThat(getResponse1.body().jsonPath().getUUID("user.id")).isEqualTo(user1.getId());

        // Check matches when db has a lowercase and searching with uppercase
        var user2 = createUserDto();

        var putResponse2 = putUser(user2);
        assertResponseCode(putResponse2, 201);
        assertUserExists(user2.getId(), true);

        user2.setEmail(user2.getEmail().toUpperCase());
        var getResponse2 = doGetRequest(USERS_ENDPOINT + "/by-email/" + user1.getEmail().toUpperCase(), null);
        assertResponseCode(getResponse2, 200);
        assertThat(getResponse2.body().jsonPath().getUUID("user.id")).isEqualTo(user1.getId());
    }

    @DisplayName("Get users by app active status")
    @Test
    void userFilteredByAppActiveStatus() throws JsonProcessingException {

        // Set up
        CreateCourtDTO activeAccessCourt = createCourt();
        putCourt(activeAccessCourt);
        assertCourtExists(activeAccessCourt.getId(), true);

        CreateCourtDTO inactiveAccessCourt = createCourt();
        putCourt(inactiveAccessCourt);
        assertCourtExists(inactiveAccessCourt.getId(), true);

        CreateUserDTO user = createUserDto();
        UUID roleId = createRole(TestingSupportRoles.LEVEL_1);

        CreateAppAccessDTO inactiveAccess = createAppAccessDto(user.getId(), inactiveAccessCourt.getId(), roleId);
        inactiveAccess.setActive(false);
        inactiveAccess.setDefaultCourt(false);

        CreateAppAccessDTO activeAccess = createAppAccessDto(user.getId(), activeAccessCourt.getId(), roleId);

        user.setAppAccess(Set.of(activeAccess, inactiveAccess));
        putUser(user);
        assertUserExists(user.getId(), true);

        // Tests

        // No filters applied: defaults to showing all app access, active or inactive
        checkExpectedUserList(null, null, user.getEmail(),
                              1, 2, user.getId());

        // Filtering for active app access only
        checkExpectedUserList(true, null, user.getEmail(),
                              1, 1, user.getId());

        // Filtering by court and active access only: shows active app access for activeAccessCourt
        checkExpectedUserList(true, activeAccessCourt.getId(), user.getEmail(),
                              1, 1, user.getId());

        // Filter by court and active app access only: both results filtered out
        checkExpectedUserList(true, inactiveAccessCourt.getId(), user.getEmail(),
                              0, 0, null);

        // Filter by inactive app access only: shows inactive app access when not filtering by court
        checkExpectedUserList(false, null, user.getEmail(),
                              1, 1, user.getId());

        // Filter by inactive access and court: both results filtered out
        checkExpectedUserList(false, activeAccessCourt.getId(), user.getEmail(),
                              0, 0, null);

        // Filter by inactive access and court: shows inactive app access for inactiveAccessCourt
        checkExpectedUserList(false, inactiveAccessCourt.getId(), user.getEmail(),
                              1, 1, user.getId());

        // delete "active" app access
        user.setAppAccess(Set.of());
        putUser(user);
        assertUserExists(user.getId(), true);
        // app access was deleted: user is updated
        checkExpectedUserList(false, null, user.getEmail(),
                              1, 2, user.getId());
    }

    private void checkExpectedUserList(final Boolean shouldFilterByAppAccess,
                                       final UUID courtId,
                                       final String email,
                                       final int expectedUserCount,
                                       final int expectedAppAccessCount,
                                       final UUID expectedUserId) {

        StringBuilder endpointBuilder = new StringBuilder(USERS_ENDPOINT).append("?");
        if (shouldFilterByAppAccess != null) {
            endpointBuilder.append("appActive=").append(shouldFilterByAppAccess).append("&");
        }
        if (courtId != null) {
            endpointBuilder.append("courtId=").append(courtId).append("&");
        }
        if (email != null) {
            endpointBuilder.append("email=").append(email);
        }

        String endpoint = endpointBuilder.toString();
        Response response = doGetRequest(endpoint, TestingSupportRoles.SUPER_USER);
        assertResponseCode(response, 200);
        assertThat(response.body().jsonPath().getInt("page.totalElements")).isEqualTo(expectedUserCount);
        if (expectedUserCount > 0) {
            assertThat(response.body().jsonPath().getUUID("_embedded.userDTOList[0].id"))
                .isEqualTo(expectedUserId);
            assertThat(response.body().jsonPath().getList("_embedded.userDTOList[0].app_access"))
                .hasSize(expectedAppAccessCount);
        }

    }

    @DisplayName("Scenario: Should not create/update a user with un-sanitised data")
    @Test
    void shouldNotCreateUserWithUnsafeData() throws JsonProcessingException {
        var dto = createUserDto();
        dto.setOrganisation("<script>alert(1)</script>");
        dto.setFirstName("<br>First</br>");
        dto.setLastName("<img src='x' onerror='alert(1)'>Last</img>");
        dto.setPhoneNumber("<script>alert(1)</script>");
        var createResponse = putUser(dto);
        assertResponseCode(createResponse, 400);
        assertThat(createResponse.body().jsonPath().getString("organisation"))
            .contains("potentially malicious content");
        assertThat(createResponse.body().jsonPath().getString("firstName"))
            .contains("potentially malicious content");
        assertThat(createResponse.body().jsonPath().getString("lastName"))
            .contains("potentially malicious content");
        assertThat(createResponse.body().jsonPath().getString("phoneNumber"))
            .contains("potentially malicious content");
    }

    private UserDTO getUserById(UUID userId) {
        Response response = doGetRequest(USERS_ENDPOINT + "/" + userId, TestingSupportRoles.SUPER_USER);
        assertResponseCode(response, 200);
        return response.getBody().jsonPath().getObject("", UserDTO.class);
    }

    private void assertPutResponseMatchesDto(CreateUserDTO dto) {
        var getResponse = doGetRequest(USERS_ENDPOINT + "/" + dto.getId(), TestingSupportRoles.SUPER_USER);
        assertResponseCode(getResponse, 200);
        assertThat(getResponse.getBody().jsonPath().getUUID("id")).isEqualTo(dto.getId());
        assertThat(getResponse.getBody().jsonPath().getString("email")).isEqualTo(dto.getEmail());
        assertThat(getResponse.getBody().jsonPath().getString("first_name")).isEqualTo(dto.getFirstName());
        assertThat(getResponse.getBody().jsonPath().getString("last_name")).isEqualTo(dto.getLastName());
    }

    private CreateUserDTO createUserDto() {
        var userId = UUID.randomUUID();
        var dto = new CreateUserDTO();
        dto.setId(userId);
        dto.setEmail(userId + "@test.com");
        dto.setFirstName("Example");
        dto.setLastName("User");
        dto.setPortalAccess(Set.of());
        dto.setAppAccess(Set.of());
        dto.setOrganisation("Example Organisation");
        dto.setPhoneNumber("1234567890");
        return dto;
    }

    private CreateAppAccessDTO createAppAccessDto(UUID userId, UUID courtId, UUID roleId) {
        var dto = new CreateAppAccessDTO();
        dto.setId(UUID.randomUUID());
        dto.setUserId(userId);
        dto.setCourtId(courtId);
        dto.setRoleId(roleId);
        dto.setActive(true);
        dto.setDefaultCourt(true);
        return dto;
    }

    private CreateInviteDTO createInviteDto(UUID userId, String firstName, String lastName, String email) {
        var dto = new CreateInviteDTO();
        dto.setUserId(userId);
        dto.setFirstName(firstName);
        dto.setLastName(lastName);
        dto.setEmail(email);
        dto.setOrganisation("Example Organisation");
        dto.setPhone("1234567890");
        return dto;
    }

    private UUID createRole(TestingSupportRoles role) {
        return doPostRequest(format("/testing-support/create-role?roleName=%s", role.name()),
                             TestingSupportRoles.SUPER_USER)
            .body()
            .jsonPath().getUUID("roleId");
    }
}
