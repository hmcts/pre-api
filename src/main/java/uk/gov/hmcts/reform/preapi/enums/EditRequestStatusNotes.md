Temporary notes for @Ruth.Bovell to write edit request functional tests

# Edit request journey:

```mermaid
graph TD;
    DRAFT-->SUBMITTED;
    SUBMITTED-->APPROVED;
    SUBMITTED-->REJECTED;
    REJECTED-->DRAFT;
    APPROVED-->PROCESSING;
    PROCESSING-->COMPLETE;
    PROCESSING-->ERROR;
```

_The first half is still manual but we're about to make it automated.
Functional tests to cover this half are non-existent._

### DRAFT
Being worked on by advocate.

Current: Drafts are sent by email to court group email address.

Will become: form submitted on portal

### SUBMITTED
Gets to court clerk by email. The email notification should be received by court group email and by shared-with users.

Email is forwarded by court clerk to judge. (This will not change - judges will not be on PRE.)

Court clerk awaits judgment.

### APPROVED or REJECTED
The judge makes a decision and replies to the court group email address.

Current: Court clerk emails the editor email address. This is picked up by the 2LS team. They submit a CSV form via the Portal. This hits the temporary API endpoint and creates the edit requests as ~~PENDING~~ APPROVED.

Will become: Court clerk enters the decision via ~~Power Platform~~ the new frontend User Interface.

---

_The second half of the editing process is already automated._

_Entry point: portal form to submit CSV._

_Some functional tests exist but we need extra regression tests for S28-5018._

---

### ~~PENDING~~ APPROVED
Once approved, the edit requests wait for cron job to pick them up.
The cron job picks up the latest approved edit request, every _N_ minutes.

### PROCESSING
Cron job is actively creating an edited recording.

### COMPLETE or ERROR
Edits have been successfully or unsuccessfully applied, and the edit request is marked as COMPLETE or ERROR.



