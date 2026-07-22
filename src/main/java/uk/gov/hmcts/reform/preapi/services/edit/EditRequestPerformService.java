package uk.gov.hmcts.reform.preapi.services.edit;


import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.preapi.dto.CreateRecordingDTO;
import uk.gov.hmcts.reform.preapi.dto.EditRequestDTO;
import uk.gov.hmcts.reform.preapi.entities.EditRequest;
import uk.gov.hmcts.reform.preapi.enums.CaseState;
import uk.gov.hmcts.reform.preapi.enums.EditRequestStatus;
import uk.gov.hmcts.reform.preapi.exception.ResourceInWrongStateException;
import uk.gov.hmcts.reform.preapi.media.edit.EditInstructions;
import uk.gov.hmcts.reform.preapi.services.RecordingService;

import java.util.Optional;
import java.util.UUID;

import static uk.gov.hmcts.reform.preapi.media.edit.EditInstructions.fromJson;
import static uk.gov.hmcts.reform.preapi.utils.JsonUtils.toJson;

@Slf4j
@Service
public class EditRequestPerformService {
    private final IEditingService editingService;
    private final AssetGenerationService assetGenerationService;
    private final EditRequestCrudService editRequestCrudService;
    private final RecordingService recordingService;

    @Autowired
    public EditRequestPerformService(IEditingService editingService,
                                     AssetGenerationService assetGenerationService,
                                     EditRequestCrudService editRequestCrudService,
                                     RecordingService recordingService) {
        this.editingService = editingService;
        this.assetGenerationService = assetGenerationService;
        this.editRequestCrudService = editRequestCrudService;
        this.recordingService = recordingService;
    }

    public void performEditForNextPendingRequest(Boolean reencodeOnly) {
        // claims the oldest existing pending request and performs edit
        editRequestCrudService.getNextPendingEditRequest(reencodeOnly)
            .ifPresentOrElse(
                this::attemptPerformEditRequest,
                () -> log.info("No pending edit requests found"));
    }

    @Transactional
    public void attemptPerformEditRequest(EditRequest editRequest) {
        log.info("Attempting to perform EditRequest {}", editRequest.getId());
        EditRequest lockedRequest;
        try {
            lockedRequest = markAsProcessing(editRequest.getId());
        } catch (PessimisticLockingFailureException | ResourceInWrongStateException e) {
            // edit request is locked or has already been updated to a different state so it is skipped
            log.info("Skipping EditRequest {}, already reserved by another process", editRequest.getId());
            return;
        } catch (Exception e) {
            log.error("Error while reserving EditRequest {}", editRequest.getId(), e);
            return;
        }

        try {
            performEdit(lockedRequest);
        } catch (InterruptedException e) {
            log.error("Error while performing EditRequest {}", editRequest.getId(), e);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Error while performing EditRequest {}", editRequest.getId(), e);
        }
    }

    private void performEdit(EditRequest request) throws InterruptedException {
        UUID newRecordingId = UUID.randomUUID();
        try {
            EditInstructions editInstructions = fromJson(request.getEditInstruction());
            ensureSourceRecordingCaseIsOpen(request, editInstructions);
            editingService.performEdit(newRecordingId, request);
            String filename = assetGenerationService.generateAsset(newRecordingId, request);
            CreateRecordingDTO createDto = createRecordingDto(newRecordingId, filename, request, editInstructions);
            upsertRecording(createDto, editInstructions);
        } catch (Exception e) {
            markRequestAsError(request.getId(), e);
            throw e;
        }

        editRequestCrudService.updateEditRequestStatus(request.getId(), EditRequestStatus.COMPLETE);
    }

    private void ensureSourceRecordingCaseIsOpen(EditRequest request, EditInstructions editInstructions) {
        if (editInstructions.isForceReencode()) {
            return;
        }

        EditRequestValidator.ensureEditRequestHasSourceRecording(request);
        CaseState caseState = request.getSourceRecording()
            .getCaptureSession()
            .getBooking()
            .getCaseId()
            .getState();

        if (caseState != CaseState.OPEN) {
            throw new ResourceInWrongStateException(
                "Recording",
                request.getSourceRecording().getId(),
                caseState,
                "OPEN"
            );
        }
    }

    private EditRequest markAsProcessing(UUID editId) {
        log.info("Performing Edit Request: {}", editId);
        // retrieves locked edit request
        EditRequestDTO request = editRequestCrudService.findById(editId);
        EditRequestValidator.ensureStatusIsPendingBeforeProcessingEdit(request);
        return editRequestCrudService.updateEditRequestStatus(request.getId(), EditRequestStatus.PROCESSING);
    }

    private @NotNull CreateRecordingDTO createRecordingDto(UUID newRecordingId,
                                                           String filename,
                                                           EditRequest request,
                                                           EditInstructions editInstructions) {
        UUID parentId = request.getSourceRecording().getParentRecording() == null
            ? request.getSourceRecording().getId()
            : request.getSourceRecording().getParentRecording().getId();

        // if edit on edit without original edits saved (legacy edit),
        //  then these edits will not align with the original timeline
        EditInstructionDump dump = new EditInstructionDump(request.getId(), editInstructions);

        return new CreateRecordingDTO(
            newRecordingId,
            parentId,
            request.getSourceRecording().getCaptureSession().getId(),
            recordingService.getNextVersionNumber(parentId),
            filename,
            // duration is auto-generated
            null,
            toJson(dump)
        );
    }

    private void upsertRecording(CreateRecordingDTO createDto, EditInstructions editInstructions) {
        if (editInstructions.isForceReencode()) {
            recordingService.forceUpsert(createDto);
            return;
        }

        recordingService.upsert(createDto);
    }

    private void markRequestAsError(UUID requestId, Exception originalException) {
        try {
            editRequestCrudService.updateEditRequestStatus(requestId, EditRequestStatus.ERROR);
        } catch (Exception statusUpdateException) {
            log.error("Failed to mark EditRequest {} as ERROR after perform failure", requestId, statusUpdateException);
            originalException.addSuppressed(statusUpdateException);
        }
    }

    private record EditInstructionDump(UUID editRequestId, EditInstructions editInstructions) {
    }
}
