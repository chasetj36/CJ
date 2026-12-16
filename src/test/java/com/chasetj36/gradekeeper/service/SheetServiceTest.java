package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.GradeSheetDao;
import com.chasetj36.gradekeeper.model.GradeSubmit;
import com.chasetj36.gradekeeper.model.SheetState;
import com.chasetj36.gradekeeper.common.JsonUtil;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Service regressions use an isolated transactional fake, never the user's database. */
class SheetServiceTest {
    private final FakeGrades dao = new FakeGrades();
    private boolean committed, rolledBack;
    private final Connection connection = (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getAutoCommit": return true;
                    case "commit": committed = true; return null;
                    case "rollback": rolledBack = true; return null;
                    case "setAutoCommit": case "close": return null;
                    default: throw new UnsupportedOperationException(method.getName());
                }
            });
    private final SheetService service = new SheetService(dao, () -> connection);

    private GradeSubmit body(String... scores) {
        GradeSubmit body = new GradeSubmit();
        body.setVersion(4);
        List<GradeSubmit.Row> rows = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            GradeSubmit.Row row = new GradeSubmit.Row();
            row.setStudentId(10L + i);
            row.setScore(scores[i]);
            rows.add(row);
        }
        body.setRows(rows);
        return body;
    }

    @Test void confirmPublishesNewInputRatherThanOldSavedScore() {
        service.confirm(1, 7, body("90", "75"));
        assertEquals(0, dao.published.get(10L).compareTo(new BigDecimal("90")));
        assertEquals(0, dao.published.get(11L).compareTo(new BigDecimal("75")));
        assertEquals(5, dao.version);
        assertEquals("confirmed", dao.status);
        assertTrue(committed);
        assertFalse(rolledBack);
        assertEquals(1, new HashSet<>(dao.batches).size(), "score edits and publication share one batch");
        assertTrue(dao.actions.contains("update"));
        assertTrue(dao.actions.contains("confirm"));
    }

    @Test void confirmCanFillAnUnsavedBlankAndAcceptsZero() {
        dao.scores.put(10L, null);
        service.confirm(1, 7, body("0", "100"));
        assertEquals(BigDecimal.ZERO, dao.published.get(10L));
        assertTrue(committed);
    }

    @Test void clearingAValueBlocksConfirmWithoutWritingAnything() {
        ApiException error = assertThrows(ApiException.class, () -> service.confirm(1, 7, body("", "90")));
        assertEquals("INCOMPLETE_SHEET", error.getCode());
        assertNoWrites();
    }

    @Test void invalidScoreRejectsTheEntireSubmission() {
        for (String invalid : List.of("-1", "101", "1.23", "abc")) {
            ApiException error = assertThrows(ApiException.class,
                    () -> service.confirm(1, 7, body("90", invalid)));
            assertEquals("INVALID_SCORES", error.getCode());
            assertNoWrites();
        }
    }

    @Test void foreignStudentCannotBeSubmitted() {
        GradeSubmit body = body("90");
        body.getRows().get(0).setStudentId(999L);
        ApiException error = assertThrows(ApiException.class, () -> service.confirm(1, 7, body));
        assertEquals("INVALID_SCORES", error.getCode());
        assertNoWrites();
    }

    @Test void staleVersionDoesNotOverwriteCurrentResults() {
        GradeSubmit body = body("90", "95");
        body.setVersion(3);
        assertEquals("VERSION_CONFLICT",
                assertThrows(ApiException.class, () -> service.confirm(1, 7, body)).getCode());
        assertNoWrites();
    }

    @Test void lockedAndOtherTeachersCannotConfirm() {
        assertEquals(403, assertThrows(ApiException.class,
                () -> service.confirm(2, 7, body("90", "95"))).getStatus());
        dao.status = "confirmed";
        assertEquals("SHEET_LOCKED", assertThrows(ApiException.class,
                () -> service.confirm(1, 7, body("90", "95"))).getCode());
        assertNoWrites();
    }

    @Test void omittedOldRowsAreRevalidatedAgainstCurrentSettings() {
        dao.scores.put(11L, new BigDecimal("101"));
        assertEquals("INVALID_SCORES", assertThrows(ApiException.class,
                () -> service.confirm(1, 7, body("90"))).getCode());
        assertNoWrites();
    }

    @Test void unchangedFractionRemainsThroughSaveWithLowerPrecision() {
        dao.decimals = 0;
        dao.scores.put(10L, new BigDecimal("59.90"));
        service.saveDraft(1, 7, body("059.9", "86"));
        assertEquals(new BigDecimal("59.90"), dao.scores.get(10L));
        assertEquals(new BigDecimal("86"), dao.scores.get(11L));
        assertTrue(committed);
    }

    @Test void omittedFractionIsPublishedUnchangedAfterPrecisionReduction() {
        dao.decimals = 0;
        dao.scores.put(11L, new BigDecimal("59.9"));
        service.confirm(1, 7, body("86"));
        assertEquals(new BigDecimal("59.9"), dao.published.get(11L));
        assertEquals("confirmed", dao.status);
    }

    @Test void changedFractionIsStillRejectedAfterPrecisionReduction() {
        dao.decimals = 0;
        dao.scores.put(10L, new BigDecimal("59.9"));
        assertEquals("INVALID_SCORES", assertThrows(ApiException.class,
                () -> service.saveDraft(1, 7, body("59.8", "86"))).getCode());
        assertNoWrites();
        assertEquals("INVALID_SCORES", assertThrows(ApiException.class,
                () -> service.confirm(1, 7, body("59.8", "86"))).getCode());
        assertNoWrites();
    }

    @Test void duplicateRowsAreRejectedWithoutSaving() {
        GradeSubmit body = body("90", "95");
        body.getRows().get(1).setStudentId(10L);
        assertThrows(ApiException.class, () -> service.confirm(1, 7, body));
        assertNoWrites();
    }

    @Test void publicationFailureRollsBackTheWholeTransaction() {
        dao.failPublish = true;
        assertThrows(IllegalStateException.class, () -> service.confirm(1, 7, body("90", "95")));
        assertTrue(rolledBack);
        assertFalse(committed);
        assertTrue(dao.published.isEmpty());
    }

    @Test void notificationFailureAlsoRollsBackPublication() {
        dao.failNotify = true;
        assertThrows(IllegalStateException.class, () -> service.confirm(1, 7, body("90", "95")));
        assertTrue(rolledBack);
        assertFalse(committed);
    }

    @Test void draftStillAllowsBlankAndDoesNotPublish() {
        service.saveDraft(1, 7, body("", "0"));
        assertNull(dao.scores.get(10L));
        assertEquals(BigDecimal.ZERO, dao.scores.get(11L));
        assertEquals("draft", dao.status);
        assertEquals(5, dao.version);
        assertTrue(dao.published.isEmpty());
        assertTrue(committed);
    }

    private void assertNoWrites() {
        assertEquals(0, dao.writes);
        assertTrue(dao.published.isEmpty());
        assertEquals(4, dao.version);
        assertFalse(committed);
        assertTrue(rolledBack);
    }

    static class FakeGrades extends GradeSheetDao {
        Map<Long, BigDecimal> scores = new LinkedHashMap<>();
        Map<Long, BigDecimal> published = new LinkedHashMap<>();
        List<String> batches = new ArrayList<>(), actions = new ArrayList<>();
        String status = "draft";
        int version = 4, writes, decimals = 1;
        boolean failPublish, failNotify;


        FakeGrades() { scores.put(10L, new BigDecimal("80")); scores.put(11L, new BigDecimal("70")); }

        @Override public Header lockHeader(Connection c, long id) {
            return JsonUtil.fromJson("{\"sheetId\":7,\"courseId\":2,\"classId\":3,\"teacherId\":1,"
                    + "\"maxScore\":100,\"decimalPlaces\":" + decimals + ",\"version\":" + version
                    + ",\"status\":\"" + status + "\"}", Header.class);
        }
        @Override public Map<Long, Member> members(Connection c, long course, long clazz) {
            Map<Long, Member> result = new LinkedHashMap<>();
            for (long id : new long[]{10, 11}) result.put(id, JsonUtil.fromJson(
                    "{\"studentId\":" + id + ",\"studentNo\":\"S" + id
                            + "\",\"displayName\":\"Student " + id + "\"}", Member.class));
            return result;
        }
        @Override public Map<Long, BigDecimal> scores(Connection c, long id) { return new LinkedHashMap<>(scores); }
        @Override public int confirm(Connection c, long id, int oldVersion, long operator) {
            version++; writes++; status = "confirmed"; return 1;
        }
        @Override public int touchVersion(Connection c, long id, int oldVersion) { version++; writes++; return 1; }
        @Override public Map<Long, com.chasetj36.gradekeeper.model.GradeComponents> components(Connection c, long id) { return Map.of(); }
        @Override public void upsertGrade(Connection c, long sheet, long student, BigDecimal score, long operator) {
            writes++; scores.put(student, score);
        }
        @Override public void recordPublication(Connection c,long id,String note) {}
        @Override public void notifyPublication(Connection c, long id) { if (failNotify) throw new IllegalStateException("Injected notification failure"); }
        @Override public int publishScores(Connection c, long sheet) {
            if (failPublish) throw new IllegalStateException("Injected publication failure");
            published.putAll(scores); return scores.size();
        }
        @Override public void log(Connection c, long course, long clazz, long sheet, String batch,
                long operator, String action, Long student, String before, String after, String reason) {
            actions.add(action); batches.add(batch);
        }
        @Override public void refreshSummary(Connection c, long id) {}
        @Override public SheetState loadState(Connection c, long id) {
            SheetState state = new SheetState();
            state.setVersion(version); state.setStatus(status);
            return state;
        }
    }
}
