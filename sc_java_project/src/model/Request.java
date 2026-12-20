package model;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import model.Groups.Area;
import model.Groups.Group;
import model.Support.IdSequence;
import model.Support.Status;
import model.Users.GroupLeader;

// ============================================================================
// REQUESTS, APPLICATIONS AND CERTIFICATES
// ============================================================================
public class Request {
    public Integer requestID;
    public LocalDate requestDate, approvalDate;
    public String requestType = Status.REQ_ESTABLISH;     // Establishment or Unlock
    public String requestStatus, groupName, description, decisionNote = "";
    public Area area;                          // association
    public GroupLeader requester;              // association
    public Group createdGroup;                 // set when an establishment request is approved
    public Group targetGroup;                  // the locked group of an unlock request

    /** Group establishment request. */
    public Request(Integer requestID, LocalDate requestDate, String groupName, String description,
            Area area, GroupLeader requester) {
        this.requestID = requestID;
        this.requestDate = requestDate;
        this.requestStatus = Status.SUBMITTED;
        this.groupName = groupName;
        this.description = description;
        this.area = area;
        this.requester = requester;
    }

    /** Unlock request for a locked group. */
    public static Request unlock(Integer requestID, LocalDate requestDate, Group group, String reason, GroupLeader requester) {
        Request r = new Request(requestID, requestDate, group.groupName, reason, group.area, requester);
        r.requestType = Status.REQ_UNLOCK;
        r.targetGroup = group;
        return r;
    }

    public boolean isUnlock() { return Status.REQ_UNLOCK.equals(requestType); }
    public boolean isPending() { return Status.SUBMITTED.equals(requestStatus); }

    /** Site admin decision. Approving an establishment creates the group; approving an unlock re-opens the group. */
    public Group decide(boolean approve, String note) {
        approvalDate = LocalDate.now();
        decisionNote = note == null ? "" : note;
        String what = isUnlock() ? "unlock '" + groupName + "'" : "establish '" + groupName + "'";
        String noteText = decisionNote.isEmpty() ? "" : " Admin notes: " + decisionNote;
        if (!approve) {
            requestStatus = Status.REJECTED;
            requester.receive("Your request to " + what + " was rejected." + noteText);
            return null;
        }
        requestStatus = Status.APPROVED;
        if (isUnlock()) {
            targetGroup.unlock();
            requester.receive("Your request to " + what + " was approved." + noteText);
            return null;
        }
        createdGroup = new Group(IdSequence.nextGroupID(), groupName, Status.ACTIVE, 0);
        createdGroup.description = description;
        createdGroup.createdDate = LocalDate.now();
        area.addGroup(createdGroup);
        createdGroup.leader = requester;
        requester.joinGroup(createdGroup);
        requester.receive("Your group '" + groupName + "' was approved and established." + noteText);
        return createdGroup;
    }
}

