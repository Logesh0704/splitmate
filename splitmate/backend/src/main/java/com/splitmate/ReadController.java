package com.splitmate;

import com.google.cloud.firestore.*;
import java.security.Principal;
import java.util.*;
import java.util.concurrent.ExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/groups")
public class ReadController {
    private final Firestore db;
    ReadController(Firestore db) { this.db = db; }

    @GetMapping
    List<Map<String, Object>> groups(Principal user) throws Exception {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var m : db.collectionGroup("members").whereEqualTo("userId", user.getName()).get().get().getDocuments()) {
            if (!"ACTIVE".equals(m.getString("membershipStatus"))) continue;
            DocumentSnapshot g = m.getReference().getParent().getParent().get().get();
            result.add(Map.of("groupId", g.getId(), "groupName", g.getString("groupName"),
                    "currency", g.getString("currency"), "role", m.getString("role")));
        }
        return result;
    }

    @GetMapping("/{groupId}/members")
    List<Map<String, Object>> members(@PathVariable String groupId, Principal user) throws Exception {
        requireMember(groupId, user.getName());
        return db.collection("groups/" + groupId + "/members").get().get()
                .getDocuments().stream().map(DocumentSnapshot::getData).toList();
    }

    /** Newest first. Pass the last expenseId as "after" to get the next page. */
    @GetMapping("/{groupId}/expenses")
    List<Map<String, Object>> expenses(@PathVariable String groupId, Principal user,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String after) throws Exception {
        requireMember(groupId, user.getName());
        if (limit < 1 || limit > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1-100");
        CollectionReference expenses = db.collection("groups/" + groupId + "/expenses");
        Query query = expenses.whereEqualTo("status", "ACTIVE")
                .orderBy("expenseDate", Query.Direction.DESCENDING).limit(limit);
        if (after != null) {
            if (!after.matches("[A-Za-z0-9]+")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            DocumentSnapshot last = expenses.document(after).get().get();
            if (!last.exists()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown cursor");
            query = query.startAfter(last);
        }
        return query.get().get().getDocuments().stream().map(d -> {
            Map<String, Object> data = new HashMap<>(d.getData());
            data.remove("createdAt");
            return data;
        }).toList();
    }

    private void requireMember(String groupId, String uid) throws InterruptedException, ExecutionException {
        DocumentSnapshot me = db.document("groups/" + groupId + "/members/" + uid).get().get();
        if (!"ACTIVE".equals(me.getString("membershipStatus"))) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
