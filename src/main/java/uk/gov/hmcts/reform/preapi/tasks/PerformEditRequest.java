package uk.gov.hmcts.reform.preapi.tasks;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.reform.preapi.security.service.UserAuthenticationService;
import uk.gov.hmcts.reform.preapi.services.UserService;
import uk.gov.hmcts.reform.preapi.services.edit.EditRequestPerformService;

@Slf4j
@Component
public class PerformEditRequest extends RobotUserTask {

    private final EditRequestPerformService editRequestService;
    private final boolean reencodeOnly;

    @Autowired
    public PerformEditRequest(EditRequestPerformService editRequestService,
                              UserService userService,
                              UserAuthenticationService userAuthenticationService,
                              @Value("${cron-user-email}") String cronUserEmail,
                              @Value("${PERFORM_EDIT_REQUEST_REENCODE_ONLY:false}") boolean reencodeOnly) {
        super(userService, userAuthenticationService, cronUserEmail);
        this.editRequestService = editRequestService;
        this.reencodeOnly = reencodeOnly;
    }

    @Override
    public void run() {
        signInRobotUser();
        log.info("Running PerformEditRequest task. Re-encode only: {}", reencodeOnly);

        try {
            editRequestService.performEditForNextApprovedRequest(reencodeOnly);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // preserve interrupt status
            log.warn("PerformEditRequest task interrupted", e);
        }
    }

}
