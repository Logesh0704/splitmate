package com.splitmate;

import com.google.cloud.firestore.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ExpenseController {
    record NewExpense(@NotBlank @Size(max = 120) String title, @NotNull LocalDate expenseDate,
                      @Positive @Max(1_000_000_000L) long totalAmountMinor,
                      @NotBlank String paidByMemberId,
                      @NotEmpty @Size(max = 100) List<@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]+") String> memberIds) {}

    private final Firestore db;
    ExpenseController(Firestore db) { this.db = db; }

    @PostMapping("/api/v1/groups/{groupId}/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> add(@PathVariable String groupId, @RequestHeader("Idempotency-Key") String key,
                            @Valid @RequestBody NewExpense in, Principal user) throws Throwable {
        if (!key.matches("[A-Za-z0-9-]{8,64}") || !in.paidByMemberId().matches("[A-Za-z0-9_-]+")) throw bad("Invalid key or member");
        if (new HashSet<>(in.memberIds()).size() != in.memberIds().size()) throw bad("Duplicate members");
        SortedMap<String, Long> shares = EqualSplit.split(in.totalAmountMinor(), in.memberIds());
        DocumentReference group = db.collection("groups").document(groupId);
        DocumentReference expense = group.collection("expenses").document();
        DocumentReference idem = db.collection("idempotencyKeys").document(user.getName() + "_" + key);
        String request = groupId + in; // record toString covers every field

        try {
            return db.runTransaction(tx -> {
                // All reads first
                DocumentSnapshot previous = tx.get(idem).get();
                DocumentSnapshot me = tx.get(group.collection("members").document(user.getName())).get();
                if (!"ACTIVE".equals(me.getString("membershipStatus"))) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                if (previous.exists()) {
                    if (!request.equals(previous.getString("request"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "Key reused");
                    return Map.of("expenseId", previous.getString("expenseId"));
                }
                String currency = tx.get(group).get().getString("currency");
                Set<String> involved = new TreeSet<>(shares.keySet());
                involved.add(in.paidByMemberId());
                for (String id : involved)
                    if (!"ACTIVE".equals(tx.get(group.collection("members").document(id)).get().getString("membershipStatus")))
                        throw bad("Not an active member: " + id);

                Map<String, Object> data = Map.of("expenseId", expense.getId(), "groupId", groupId, "title", in.title(),
                        "expenseDate", in.expenseDate().toString(), "totalAmountMinor", in.totalAmountMinor(),
                        "currency", currency, "splitType", "EQUAL",
                        "paidBy", List.of(Map.of("memberId", in.paidByMemberId(), "amountMinor", in.totalAmountMinor())),
                        "splits", shares.entrySet().stream().map(e -> Map.of("memberId", e.getKey(), "shareMinor", e.getValue())).toList(),
                        "createdBy", user.getName());
                Map<String, Object> stored = new HashMap<>(data);
                stored.put("status", "ACTIVE");
                stored.put("version", 1);
                stored.put("createdAt", FieldValue.serverTimestamp());
                tx.create(expense, stored);
                for (String id : involved) {
                    long paid = id.equals(in.paidByMemberId()) ? in.totalAmountMinor() : 0;
                    long share = shares.getOrDefault(id, 0L);
                    tx.set(group.collection("balances").document(id + "_" + currency), Map.of(
                            "memberId", id, "currency", currency,
                            "totalPaidMinor", FieldValue.increment(paid),
                            "totalShareMinor", FieldValue.increment(share),
                            "netBalanceMinor", FieldValue.increment(paid - share)), SetOptions.merge());
                }
                tx.create(group.collection("auditLogs").document(), Map.of("actorUserId", user.getName(),
                        "action", "CREATE", "entityType", "EXPENSE", "entityId", expense.getId(),
                        "after", data, "createdAt", FieldValue.serverTimestamp()));
                tx.create(idem, Map.of("request", request, "expenseId", expense.getId(),
                        "expiresAt", com.google.cloud.Timestamp.ofTimeSecondsAndNanos(System.currentTimeMillis() / 1000 + 86400, 0)));
                return Map.of("expenseId", expense.getId());
            }).get();
        } catch (ExecutionException e) {
            for (Throwable t = e; t != null; t = t.getCause())
                if (t instanceof ResponseStatusException r) throw r;
            throw e;
        }
    }

    private static ResponseStatusException bad(String why) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, why); }
}
