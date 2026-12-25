package com.splitmate;

import com.google.cloud.firestore.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import java.util.concurrent.ExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {
    record NewGroup(@NotBlank @Size(max = 80) String groupName, @Pattern(regexp = "AED|INR|USD") @NotNull String currency,
                    @NotBlank String displayName) {}
    record NewGuest(@NotBlank @Size(max = 80) String displayName) {}

    private final Firestore db;
    GroupController(Firestore db) { this.db = db; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> create(@Valid @RequestBody NewGroup in, Principal user) throws Exception {
        DocumentReference group = db.collection("groups").document();
        DocumentReference member = group.collection("members").document(user.getName());
        WriteBatch batch = db.batch();
        batch.create(group, Map.of("groupName", in.groupName(), "currency", in.currency(), "timeZone", "Asia/Dubai",
                "createdBy", user.getName(), "status", "ACTIVE", "createdAt", FieldValue.serverTimestamp()));
        batch.create(member, member(member.getId(), user.getName(), in.displayName(), "OWNER"));
        batch.commit().get();
        return Map.of("groupId", group.getId(), "memberId", member.getId());
    }

    @PostMapping("/{groupId}/members/guests")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> addGuest(@PathVariable String groupId, @Valid @RequestBody NewGuest in, Principal user)
            throws InterruptedException, ExecutionException {
        DocumentSnapshot me = requireMember(groupId, user.getName());
        if ("MEMBER".equals(me.getString("role"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        DocumentReference guest = db.collection("groups").document(groupId).collection("members").document();
        guest.create(member(guest.getId(), null, in.displayName(), "MEMBER")).get();
        return Map.of("memberId", guest.getId());
    }

    @GetMapping("/{groupId}/balances")
    List<Map<String, Object>> balances(@PathVariable String groupId, Principal user) throws Exception {
        requireMember(groupId, user.getName());
        return db.collection("groups").document(groupId).collection("balances").get().get()
                .getDocuments().stream().map(DocumentSnapshot::getData).toList();
    }

    /** A signed-in member's document ID is their uid. Non-members get 404 so group IDs are not confirmed. */
    private DocumentSnapshot requireMember(String groupId, String uid) throws InterruptedException, ExecutionException {
        DocumentSnapshot me = db.document("groups/" + groupId + "/members/" + uid).get().get();
        if (!"ACTIVE".equals(me.getString("membershipStatus"))) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return me;
    }

    private static Map<String, Object> member(String id, String userId, String name, String role) {
        Map<String, Object> m = new HashMap<>();
        m.put("memberId", id);
        m.put("userId", userId);
        m.put("displayName", name);
        m.put("role", role);
        m.put("membershipStatus", "ACTIVE");
        m.put("joinedOn", LocalDate.now(ZoneId.of("Asia/Dubai")).toString());
        return m;
    }
}
